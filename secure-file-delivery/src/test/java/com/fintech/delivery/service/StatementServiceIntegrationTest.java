package com.fintech.delivery.service;

import com.fintech.delivery.dto.*;
import com.fintech.delivery.model.Statement;
import com.fintech.delivery.model.enums.StatementPeriod;
import com.fintech.delivery.model.enums.StatementStatus;
import com.fintech.delivery.repository.DownloadTokenRepository;
import com.fintech.delivery.repository.StatementRepository;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.*;
import java.time.*;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@SpringBootTest
@ActiveProfiles("test")
class StatementServiceIntegrationTest {

    @Autowired StatementService statementService;
    @Autowired StatementRepository statementRepo;
    @Autowired DownloadTokenRepository tokenRepo;

    // StorageService is real but we mock it so no real disk I/O needed for most tests
    @MockBean StorageService storageService;

    @BeforeEach
    void setUp() {
        tokenRepo.deleteAll();
        statementRepo.deleteAll();
    }

    // -------------------------------------------------------
    // upload + findById + listStatements
    // -------------------------------------------------------

    @Test
    void upload_andFindById_roundtrip() throws IOException {
        StorageService.StoredFile sf = new StorageService.StoredFile("s.pdf", "/tmp/s.pdf", 100L, "ck");
        when(storageService.store(any(), eq("C1"))).thenReturn(sf);

        MockMultipartFile file = new MockMultipartFile("f", "s.pdf", "application/pdf", "data".getBytes());
        StatementResponse created = statementService.upload(file, "C1", "A1",
            StatementPeriod.MONTHLY, LocalDateTime.of(2024, 1, 1, 0, 0), LocalDateTime.of(2024, 1, 31, 23, 59), "desc");

        assertThat(created.id()).isNotNull();
        assertThat(created.customerId()).isEqualTo("C1");

        var found = statementService.findById(created.id(), "C1");
        assertThat(found).isPresent();
        assertThat(found.get().originalFilename()).isEqualTo("s.pdf");
    }

    @Test
    void listStatements_excludesDeleted() throws IOException {
        StorageService.StoredFile sf = new StorageService.StoredFile("s.pdf", "/tmp/s.pdf", 100L, "ck");
        when(storageService.store(any(), any())).thenReturn(sf);

        MockMultipartFile file = new MockMultipartFile("f", "s.pdf", "application/pdf", "data".getBytes());
        StatementResponse stmt = statementService.upload(file, "C1", "A1",
            StatementPeriod.MONTHLY, LocalDateTime.now(), LocalDateTime.now().plusDays(30), null);

        doNothing().when(storageService).deleteFile(any());
        statementService.deleteStatement(stmt.id(), "C1");

        var list = statementService.listStatements("C1", null, null, null, 1, 20);
        assertThat(list.items()).isEmpty();
    }

    @Test
    void listStatements_allFilters_returnsMatchingOnly() throws IOException {
        StorageService.StoredFile sf = new StorageService.StoredFile("s.pdf", "/tmp/s.pdf", 100L, "ck");
        when(storageService.store(any(), any())).thenReturn(sf);

        MockMultipartFile file = new MockMultipartFile("f", "s.pdf", "application/pdf", "data".getBytes());
        statementService.upload(file, "C1", "A1", StatementPeriod.MONTHLY,
            LocalDateTime.now(), LocalDateTime.now().plusDays(30), null);
        statementService.upload(file, "C2", "A2", StatementPeriod.ANNUAL,
            LocalDateTime.now(), LocalDateTime.now().plusDays(365), null);

        var list = statementService.listStatements("C1", "A1", StatementPeriod.MONTHLY, StatementStatus.ACTIVE, 1, 20);
        assertThat(list.total()).isEqualTo(1);
        assertThat(list.items().get(0).customerId()).isEqualTo("C1");
    }

    @Test
    void findById_withoutCustomerId_returnsStatement() throws IOException {
        StorageService.StoredFile sf = new StorageService.StoredFile("s.pdf", "/tmp/s.pdf", 100L, "ck");
        when(storageService.store(any(), any())).thenReturn(sf);

        MockMultipartFile file = new MockMultipartFile("f", "s.pdf", "application/pdf", "data".getBytes());
        StatementResponse created = statementService.upload(file, "C1", "A1",
            StatementPeriod.MONTHLY, LocalDateTime.now(), LocalDateTime.now().plusDays(30), null);

        var found = statementService.findById(created.id(), null);
        assertThat(found).isPresent();
    }

    @Test
    void findById_deletedStatement_returnsEmpty() throws IOException {
        StorageService.StoredFile sf = new StorageService.StoredFile("s.pdf", "/tmp/s.pdf", 100L, "ck");
        when(storageService.store(any(), any())).thenReturn(sf);
        doNothing().when(storageService).deleteFile(any());

        MockMultipartFile file = new MockMultipartFile("f", "s.pdf", "application/pdf", "data".getBytes());
        StatementResponse created = statementService.upload(file, "C1", "A1",
            StatementPeriod.MONTHLY, LocalDateTime.now(), LocalDateTime.now().plusDays(30), null);

        statementService.deleteStatement(created.id(), "C1");

        assertThat(statementService.findById(created.id(), "C1")).isEmpty();
    }

    // -------------------------------------------------------
    // createDownloadLink + processDownload
    // -------------------------------------------------------

    @Test
    void createDownloadLink_andProcessDownload_fullFlow() throws IOException {
        // Set up a real statement in DB
        StorageService.StoredFile sf = new StorageService.StoredFile("stmt.pdf", "/tmp/stmt.pdf", 200L, "csum");
        when(storageService.store(any(), any())).thenReturn(sf);

        MockMultipartFile file = new MockMultipartFile("f", "stmt.pdf", "application/pdf", "data".getBytes());
        StatementResponse stmt = statementService.upload(file, "C1", "A1",
            StatementPeriod.MONTHLY, LocalDateTime.now(), LocalDateTime.now().plusDays(30), null);

        // create link
        when(storageService.exists("/tmp/stmt.pdf")).thenReturn(true);
        DownloadLinkResponse link = statementService.createDownloadLink(
            stmt.id(), "C1", 60, 2, "http://localhost:8082");

        assertThat(link.token()).isNotBlank();
        assertThat(link.maxDownloads()).isEqualTo(2);

        // process download twice — on second it should mark used
        when(storageService.readFile("/tmp/stmt.pdf")).thenReturn("pdf-content".getBytes());

        StatementService.FileDownload d1 = statementService.processDownload(link.token(), "1.1.1.1");
        assertThat(d1.content()).isEqualTo("pdf-content".getBytes());

        StatementService.FileDownload d2 = statementService.processDownload(link.token(), "1.1.1.2");
        assertThat(d2.filename()).isEqualTo("stmt.pdf");

        // third attempt should throw GONE
        assertThatThrownBy(() -> statementService.processDownload(link.token(), "1.1.1.3"))
            .isInstanceOf(ResponseStatusException.class)
            .extracting(e -> ((ResponseStatusException) e).getStatusCode().value())
            .isEqualTo(410);
    }

    @Test
    void processDownload_invalidJwt_throwsUnauthorized() {
        assertThatThrownBy(() -> statementService.processDownload("not.a.valid.token", null))
            .isInstanceOf(ResponseStatusException.class)
            .extracting(e -> ((ResponseStatusException) e).getStatusCode().value())
            .isEqualTo(401);
    }

    // -------------------------------------------------------
    // deleteStatement
    // -------------------------------------------------------

    @Test
    void deleteStatement_notFound_returnsFalse() {
        assertThat(statementService.deleteStatement(UUID.randomUUID(), "C1")).isFalse();
    }

    @Test
    void deleteStatement_wrongCustomer_returnsFalse() throws IOException {
        StorageService.StoredFile sf = new StorageService.StoredFile("s.pdf", "/tmp/s.pdf", 100L, "ck");
        when(storageService.store(any(), any())).thenReturn(sf);

        MockMultipartFile file = new MockMultipartFile("f", "s.pdf", "application/pdf", "data".getBytes());
        StatementResponse created = statementService.upload(file, "C1", "A1",
            StatementPeriod.MONTHLY, LocalDateTime.now(), LocalDateTime.now().plusDays(30), null);

        assertThat(statementService.deleteStatement(created.id(), "WRONG-CUST")).isFalse();
    }
}

