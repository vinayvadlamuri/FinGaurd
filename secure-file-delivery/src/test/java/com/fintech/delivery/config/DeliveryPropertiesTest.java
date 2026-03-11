package com.fintech.delivery.config;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DeliveryPropertiesTest {

    @Test
    void defaults_areCorrect() {
        DeliveryProperties props = new DeliveryProperties();

        assertThat(props.getStorage().getPath()).isEqualTo("./storage");
        assertThat(props.getToken().getSecret()).isNotBlank();
        assertThat(props.getToken().getDefaultExpiryMinutes()).isEqualTo(60);
        assertThat(props.getToken().getMaxExpiryMinutes()).isEqualTo(1440);
    }

    @Test
    void setters_work() {
        DeliveryProperties props = new DeliveryProperties();
        props.getStorage().setPath("/custom/path");
        props.getToken().setSecret("new-secret");
        props.getToken().setDefaultExpiryMinutes(30);
        props.getToken().setMaxExpiryMinutes(720);

        assertThat(props.getStorage().getPath()).isEqualTo("/custom/path");
        assertThat(props.getToken().getSecret()).isEqualTo("new-secret");
        assertThat(props.getToken().getDefaultExpiryMinutes()).isEqualTo(30);
        assertThat(props.getToken().getMaxExpiryMinutes()).isEqualTo(720);
    }
}

