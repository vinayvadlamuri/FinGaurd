package com.fintech.delivery.service;

import com.fintech.delivery.config.DeliveryProperties;
import com.fintech.delivery.dto.*;
import com.fintech.delivery.model.DownloadToken;
import com.fintech.delivery.model.Statement;
import com.fintech.delivery.model.enums.StatementPeriod;
import com.fintech.delivery.model.enums.StatementStatus;
import com.fintech.delivery.repository.DownloadTokenRepository;
import com.fintech.delivery.repository.StatementRepository;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.time.*;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StatementServiceTest {

    @Mock StatementRepository statementRepo;
    @Mock DownloadTokenRepository tokenRepo;
    @Mock StorageService storageService;
    @Mock TokenService tokenService;

    @InjectMocks StatementService service;

    private DeliveryProperties props;

    @BeforeEach
    void setUp() {
        props = new DeliveryProperties();
        props.getToken().setMaxExpiryMinutes(1440);
        // Inject props via field (InjectMocks won't handle it because it's not a mock)
        try {
            var f = StatementService.class.getDeclaredField("props");
            f.setAccessible(true);
            f.set(service, props);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    // -------------------------------------------------------
    // upload()
    // -------------------------------------------------------

    @Test
    void upload_validPdf_returnsStatementResponse() throws IOException {
        MockMultipartFile file = new MockMultipartFile(
            "file", "stmt.pdf", "application/pdf", "pdf-content".getBytes());

        StorageService.StoredFile stored = new StorageService.StoredFile("stored.pdf", "/tmp/stored.pdf", 11L, "abc123");
        when(storageService.store(file, "CUST-1")).thenReturn(stored);

        Statement saved = buildStatement("CUST-1", "ACC-1");
        when(statementRepo.save(any())).thenReturn(saved);

        StatementResponse resp = service.upload(file, "CUST-1", "ACC-1",
            StatementPeriod.MONTHLY,
            LocalDateTime.of(2024, 1, 1, 0, 0),
            LocalDateTime.of(2024, 1, 31, 23, 59),
            "January statement");

        assertThat(resp).isNotNull();
        assertThat(resp.customerId()).isEqualTo("CUST-1");
        verify(storageService).store(file, "CUST-1");
        verify(statementRepo).save(any());
    }

    @Test
    void upload_emptyOriginalFilename_usesDefault() throws IOException {
        // MockMultipartFile with null name gives getOriginalFilename() == ""
        // The service checks != null, so "" passes and gets stored as-is.
        // Provide an explicit empty string and verify the service doesn't crash.
        MockMultipartFile file = new MockMultipartFile(
            "file", "", "application/pdf", "data".getBytes());

        StorageService.StoredFile stored = new StorageService.StoredFile("s.pdf", "/tmp/s.pdf", 4L, "hash");
        when(storageService.store(any(), any())).thenReturn(stored);

        Statement saved = buildStatement("C1", "A1");
        when(statementRepo.save(any())).thenReturn(saved);

        // should not throw
        assertThatCode(() -> service.upload(file, "C1", "A1", StatementPeriod.MONTHLY,
            LocalDateTime.now(), LocalDateTime.now().plusDays(1), null))
            .doesNotThrowAnyException();
    }

    @Test
    void upload_nullOriginalFilename_usesDefault() throws IOException {
        // When getOriginalFilename() truly returns null, the service falls back to "statement.pdf"
        // We simulate this via a custom MultipartFile stub
        org.springframework.web.multipart.MultipartFile file =
            mock(org.springframework.web.multipart.MultipartFile.class);
        when(file.getContentType()).thenReturn("application/pdf");
        when(file.getOriginalFilename()).thenReturn(null);

        StorageService.StoredFile stored = new StorageService.StoredFile("s.pdf", "/tmp/s.pdf", 4L, "hash");
        when(storageService.store(any(), any())).thenReturn(stored);

        Statement saved = buildStatement("C1", "A1");
        when(statementRepo.save(any())).thenAnswer(inv -> {
            Statement s = inv.getArgument(0);
            assertThat(s.getOriginalFilename()).isEqualTo("statement.pdf");
            return saved;
        });

        service.upload(file, "C1", "A1", StatementPeriod.MONTHLY,
            LocalDateTime.now(), LocalDateTime.now().plusDays(1), null);
    }

    @Test
    void upload_invalidContentType_throwsBadRequest() {
        MockMultipartFile file = new MockMultipartFile(
            "file", "doc.docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "data".getBytes());

        assertThatThrownBy(() -> service.upload(file, "C1", "A1",
            StatementPeriod.MONTHLY, LocalDateTime.now(), LocalDateTime.now().plusDays(1), null))
            .isInstanceOf(ResponseStatusException.class)
            .extracting(e -> ((ResponseStatusException) e).getStatusCode())
            .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void upload_ioException_throwsInternalError() throws IOException {
        MockMultipartFile file = new MockMultipartFile(
            "file", "s.pdf", "application/pdf", "data".getBytes());

        when(storageService.store(any(), any())).thenThrow(new IOException("disk full"));

        assertThatThrownBy(() -> service.upload(file, "C1", "A1",
            StatementPeriod.MONTHLY, LocalDateTime.now(), LocalDateTime.now().plusDays(1), null))
            .isInstanceOf(ResponseStatusException.class)
            .extracting(e -> ((ResponseStatusException) e).getStatusCode())
            .isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
    }

    // -------------------------------------------------------
    // listStatements()
    // -------------------------------------------------------

    @Test
    void listStatements_returnsPagedResponse() {
        Statement s = buildStatement("C1", "A1");
        Page<Statement> page = new PageImpl<>(List.of(s), PageRequest.of(0, 20), 1);
        when(statementRepo.findAll(any(Specification.class), any(PageRequest.class))).thenReturn(page);

        PagedResponse<StatementResponse> resp = service.listStatements("C1", null, null, null, 1, 20);

        assertThat(resp.total()).isEqualTo(1);
        assertThat(resp.items()).hasSize(1);
        assertThat(resp.items().get(0).customerId()).isEqualTo("C1");
    }

    @Test
    void listStatements_withAllFilters_noException() {
        Page<Statement> page = new PageImpl<>(List.of(), PageRequest.of(0, 10), 0);
        when(statementRepo.findAll(any(Specification.class), any(PageRequest.class))).thenReturn(page);

        PagedResponse<StatementResponse> resp = service.listStatements("C1", "A1",
            StatementPeriod.MONTHLY, StatementStatus.ACTIVE, 1, 10);

        assertThat(resp.total()).isEqualTo(0);
    }

    // -------------------------------------------------------
    // findById()
    // -------------------------------------------------------

    @Test
    void findById_withCustomerId_delegatesToCorrectRepo() {
        Statement s = buildStatement("C1", "A1");
        when(statementRepo.findByIdAndCustomerIdAndStatusNot(any(), eq("C1"), eq(StatementStatus.DELETED)))
            .thenReturn(Optional.of(s));

        Optional<StatementResponse> result = service.findById(s.getId(), "C1");

        assertThat(result).isPresent();
    }

    @Test
    void findById_withoutCustomerId_usesStatusQuery() {
        Statement s = buildStatement("C1", "A1");
        when(statementRepo.findByIdAndStatusNot(any(), eq(StatementStatus.DELETED)))
            .thenReturn(Optional.of(s));

        Optional<StatementResponse> result = service.findById(s.getId(), null);

        assertThat(result).isPresent();
    }

    @Test
    void findById_notFound_returnsEmpty() {
        when(statementRepo.findByIdAndCustomerIdAndStatusNot(any(), any(), any()))
            .thenReturn(Optional.empty());

        Optional<StatementResponse> result = service.findById(UUID.randomUUID(), "C1");

        assertThat(result).isEmpty();
    }

    // -------------------------------------------------------
    // createDownloadLink()
    // -------------------------------------------------------

    @Test
    void createDownloadLink_success_returnsLink() {
        Statement s = buildStatement("C1", "A1");
        when(statementRepo.findByIdAndCustomerIdAndStatusNot(eq(s.getId()), eq("C1"), eq(StatementStatus.DELETED)))
            .thenReturn(Optional.of(s));
        when(storageService.exists(anyString())).thenReturn(true);

        TokenService.TokenData tokenData = new TokenService.TokenData(
            "jwt-token-value", LocalDateTime.now(ZoneOffset.UTC).plusHours(1));
        when(tokenService.createDownloadToken(eq(s.getId()), eq("C1"), anyInt(), eq(1)))
            .thenReturn(tokenData);
        when(tokenService.hashToken("jwt-token-value")).thenReturn("hashed-token");
        when(tokenRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        DownloadLinkResponse resp = service.createDownloadLink(
            s.getId(), "C1", 60, 1, "http://localhost:8082");

        assertThat(resp.token()).isEqualTo("jwt-token-value");
        assertThat(resp.downloadUrl()).contains("/api/v1/download/jwt-token-value");
        assertThat(resp.statementId()).isEqualTo(s.getId());
    }

    @Test
    void createDownloadLink_expiryMinutesCapped() {
        Statement s = buildStatement("C1", "A1");
        when(statementRepo.findByIdAndCustomerIdAndStatusNot(any(), any(), any()))
            .thenReturn(Optional.of(s));
        when(storageService.exists(anyString())).thenReturn(true);
        when(tokenService.createDownloadToken(any(), any(), anyInt(), anyInt()))
            .thenReturn(new TokenService.TokenData("tok", LocalDateTime.now(ZoneOffset.UTC).plusMinutes(1440)));
        when(tokenService.hashToken(any())).thenReturn("hash");
        when(tokenRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // Request 9999 minutes — should be capped to maxExpiryMinutes (1440)
        service.createDownloadLink(s.getId(), "C1", 9999, 1, "http://host");

        // Verify the token was created with at most 1440 minutes
        ArgumentCaptor<Integer> minutesCaptor = ArgumentCaptor.forClass(Integer.class);
        verify(tokenService).createDownloadToken(any(), any(), minutesCaptor.capture(), anyInt());
        assertThat(minutesCaptor.getValue()).isLessThanOrEqualTo(1440);
    }

    @Test
    void createDownloadLink_statementNotFound_throwsNotFound() {
        when(statementRepo.findByIdAndCustomerIdAndStatusNot(any(), any(), any()))
            .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createDownloadLink(UUID.randomUUID(), "C1", 60, 1, "http://h"))
            .isInstanceOf(ResponseStatusException.class)
            .extracting(e -> ((ResponseStatusException) e).getStatusCode())
            .isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void createDownloadLink_fileNotInStorage_throwsInternalError() {
        Statement s = buildStatement("C1", "A1");
        when(statementRepo.findByIdAndCustomerIdAndStatusNot(any(), any(), any()))
            .thenReturn(Optional.of(s));
        when(storageService.exists(anyString())).thenReturn(false);

        assertThatThrownBy(() -> service.createDownloadLink(s.getId(), "C1", 60, 1, "http://h"))
            .isInstanceOf(ResponseStatusException.class)
            .extracting(e -> ((ResponseStatusException) e).getStatusCode())
            .isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
    }

    // -------------------------------------------------------
    // processDownload()
    // -------------------------------------------------------

    @Test
    void processDownload_success_incrementsCount() throws IOException {
        Claims claims = mock(Claims.class);
        when(tokenService.verifyToken("tok")).thenReturn(claims);
        when(tokenService.hashToken("tok")).thenReturn("hash");

        Statement s = buildStatement("C1", "A1");
        DownloadToken dt = buildDownloadToken(s, LocalDateTime.now(ZoneOffset.UTC).plusHours(1), 1, 0, false);
        when(tokenRepo.findByTokenHash("hash")).thenReturn(Optional.of(dt));
        when(storageService.exists(anyString())).thenReturn(true);
        when(storageService.readFile(anyString())).thenReturn("pdf-bytes".getBytes());
        when(tokenRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        StatementService.FileDownload result = service.processDownload("tok", "127.0.0.1");

        assertThat(result.content()).isEqualTo("pdf-bytes".getBytes());
        assertThat(result.filename()).isEqualTo("statement.pdf");
        assertThat(result.contentType()).isEqualTo("application/pdf");
        assertThat(dt.getDownloadCount()).isEqualTo(1);
        assertThat(dt.isUsed()).isTrue();
        assertThat(dt.getIpAddress()).isEqualTo("127.0.0.1");
    }

    @Test
    void processDownload_invalidToken_throwsUnauthorized() {
        when(tokenService.verifyToken("bad")).thenReturn(null);

        assertThatThrownBy(() -> service.processDownload("bad", null))
            .isInstanceOf(ResponseStatusException.class)
            .extracting(e -> ((ResponseStatusException) e).getStatusCode())
            .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void processDownload_tokenNotInDb_throwsUnauthorized() {
        when(tokenService.verifyToken("tok")).thenReturn(mock(Claims.class));
        when(tokenService.hashToken("tok")).thenReturn("hash");
        when(tokenRepo.findByTokenHash("hash")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.processDownload("tok", null))
            .isInstanceOf(ResponseStatusException.class)
            .extracting(e -> ((ResponseStatusException) e).getStatusCode())
            .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void processDownload_expiredToken_throwsUnauthorized() {
        when(tokenService.verifyToken("tok")).thenReturn(mock(Claims.class));
        when(tokenService.hashToken("tok")).thenReturn("hash");

        Statement s = buildStatement("C1", "A1");
        DownloadToken dt = buildDownloadToken(s, LocalDateTime.now(ZoneOffset.UTC).minusMinutes(1), 1, 0, false);
        when(tokenRepo.findByTokenHash("hash")).thenReturn(Optional.of(dt));

        assertThatThrownBy(() -> service.processDownload("tok", null))
            .isInstanceOf(ResponseStatusException.class)
            .extracting(e -> ((ResponseStatusException) e).getStatusCode())
            .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void processDownload_exhaustedDownloads_throwsGone() {
        when(tokenService.verifyToken("tok")).thenReturn(mock(Claims.class));
        when(tokenService.hashToken("tok")).thenReturn("hash");

        Statement s = buildStatement("C1", "A1");
        DownloadToken dt = buildDownloadToken(s, LocalDateTime.now(ZoneOffset.UTC).plusHours(1), 1, 1, true);
        when(tokenRepo.findByTokenHash("hash")).thenReturn(Optional.of(dt));

        assertThatThrownBy(() -> service.processDownload("tok", null))
            .isInstanceOf(ResponseStatusException.class)
            .extracting(e -> ((ResponseStatusException) e).getStatusCode())
            .isEqualTo(HttpStatus.GONE);
    }

    @Test
    void processDownload_fileNotInStorage_throwsInternalError() throws IOException {
        when(tokenService.verifyToken("tok")).thenReturn(mock(Claims.class));
        when(tokenService.hashToken("tok")).thenReturn("hash");

        Statement s = buildStatement("C1", "A1");
        DownloadToken dt = buildDownloadToken(s, LocalDateTime.now(ZoneOffset.UTC).plusHours(1), 3, 1, false);
        when(tokenRepo.findByTokenHash("hash")).thenReturn(Optional.of(dt));
        when(storageService.exists(anyString())).thenReturn(false);

        assertThatThrownBy(() -> service.processDownload("tok", null))
            .isInstanceOf(ResponseStatusException.class)
            .extracting(e -> ((ResponseStatusException) e).getStatusCode())
            .isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
    }

    @Test
    void processDownload_multipleAllowed_doesNotMarkUsed() throws IOException {
        when(tokenService.verifyToken("tok")).thenReturn(mock(Claims.class));
        when(tokenService.hashToken("tok")).thenReturn("hash");

        Statement s = buildStatement("C1", "A1");
        // maxDownloads=3, downloadCount=0 → after download it becomes 1, not exhausted
        DownloadToken dt = buildDownloadToken(s, LocalDateTime.now(ZoneOffset.UTC).plusHours(1), 3, 0, false);
        when(tokenRepo.findByTokenHash("hash")).thenReturn(Optional.of(dt));
        when(storageService.exists(anyString())).thenReturn(true);
        when(storageService.readFile(anyString())).thenReturn("pdf".getBytes());
        when(tokenRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.processDownload("tok", null);

        assertThat(dt.isUsed()).isFalse();
        assertThat(dt.getDownloadCount()).isEqualTo(1);
    }

    @Test
    void processDownload_nullIpAddress_noException() throws IOException {
        when(tokenService.verifyToken("tok")).thenReturn(mock(Claims.class));
        when(tokenService.hashToken("tok")).thenReturn("hash");

        Statement s = buildStatement("C1", "A1");
        DownloadToken dt = buildDownloadToken(s, LocalDateTime.now(ZoneOffset.UTC).plusHours(1), 1, 0, false);
        when(tokenRepo.findByTokenHash("hash")).thenReturn(Optional.of(dt));
        when(storageService.exists(anyString())).thenReturn(true);
        when(storageService.readFile(anyString())).thenReturn("pdf".getBytes());
        when(tokenRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        assertThatCode(() -> service.processDownload("tok", null))
            .doesNotThrowAnyException();
    }

    // -------------------------------------------------------
    // deleteStatement()
    // -------------------------------------------------------

    @Test
    void deleteStatement_found_softDeletesAndReturnsTrue() {
        Statement s = buildStatement("C1", "A1");
        when(statementRepo.findByIdAndCustomerIdAndStatusNot(eq(s.getId()), eq("C1"), eq(StatementStatus.DELETED)))
            .thenReturn(Optional.of(s));
        when(statementRepo.save(any())).thenReturn(s);

        boolean result = service.deleteStatement(s.getId(), "C1");

        assertThat(result).isTrue();
        assertThat(s.getStatus()).isEqualTo(StatementStatus.DELETED);
        verify(storageService).deleteFile(s.getFilePath());
    }

    @Test
    void deleteStatement_notFound_returnsFalse() {
        when(statementRepo.findByIdAndCustomerIdAndStatusNot(any(), any(), any()))
            .thenReturn(Optional.empty());

        boolean result = service.deleteStatement(UUID.randomUUID(), "C1");

        assertThat(result).isFalse();
        verify(storageService, never()).deleteFile(any());
    }

    // -------------------------------------------------------
    // helpers
    // -------------------------------------------------------

    private Statement buildStatement(String customerId, String accountId) {
        return Statement.builder()
            .id(UUID.randomUUID())
            .customerId(customerId)
            .accountId(accountId)
            .originalFilename("statement.pdf")
            .storedFilename("stored.pdf")
            .filePath("/tmp/stored.pdf")
            .fileSize(1024L)
            .contentType("application/pdf")
            .checksum("abc123")
            .periodType(StatementPeriod.MONTHLY)
            .periodStart(LocalDateTime.of(2024, 1, 1, 0, 0))
            .periodEnd(LocalDateTime.of(2024, 1, 31, 23, 59))
            .status(StatementStatus.ACTIVE)
            .description("test")
            .createdAt(LocalDateTime.now())
            .updatedAt(LocalDateTime.now())
            .build();
    }

    private DownloadToken buildDownloadToken(Statement stmt, LocalDateTime expiresAt,
            int maxDownloads, int downloadCount, boolean used) {
        DownloadToken dt = DownloadToken.builder()
            .id(UUID.randomUUID())
            .statement(stmt)
            .tokenHash("hash")
            .customerId(stmt.getCustomerId())
            .expiresAt(expiresAt)
            .maxDownloads(maxDownloads)
            .build();
        dt.setDownloadCount(downloadCount);
        dt.setUsed(used);
        return dt;
    }
}

