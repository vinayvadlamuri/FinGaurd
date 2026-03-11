package com.fintech.aggregation.service;

import com.fintech.aggregation.model.enums.TransactionCategory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class CategorizationServiceTest {
    private CategorizationService service;

    @BeforeEach void setUp() { service = new CategorizationService(); }

    @Test void mcc_groceries() { assertThat(service.categorize("5411",null,null)).isEqualTo(TransactionCategory.GROCERIES); }
    @Test void mcc_dining() { assertThat(service.categorize("5812",null,null)).isEqualTo(TransactionCategory.DINING); }
    @Test void mcc_travel() { assertThat(service.categorize("4511",null,null)).isEqualTo(TransactionCategory.TRAVEL); }
    @Test void keyword_merchant() { assertThat(service.categorize(null,"Walmart Supercenter",null)).isEqualTo(TransactionCategory.GROCERIES); }
    @Test void keyword_description() { assertThat(service.categorize(null,null,"Purchase at starbucks")).isEqualTo(TransactionCategory.DINING); }
    @Test void mcc_takes_precedence() { assertThat(service.categorize("5541","Amazon Gas",null)).isEqualTo(TransactionCategory.FUEL); }
    @Test void nulls_return_other() { assertThat(service.categorize(null,null,null)).isEqualTo(TransactionCategory.OTHER); }
    @Test void unknown_mcc_falls_to_keyword() { assertThat(service.categorize("9999","Walgreens Pharmacy",null)).isEqualTo(TransactionCategory.HEALTHCARE); }
}
