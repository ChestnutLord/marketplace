package com.dimidev.marketplace.model.ad;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;

@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class FavoriteAdId implements Serializable {

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "ad_id", nullable = false)
    private Long adId;
}
