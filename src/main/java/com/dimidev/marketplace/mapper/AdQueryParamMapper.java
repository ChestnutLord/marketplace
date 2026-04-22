package com.dimidev.marketplace.mapper;

import com.dimidev.marketplace.dto.ad.AdConditionParamDto;
import com.dimidev.marketplace.dto.ad.AdStatusParamDto;
import com.dimidev.marketplace.model.ad.Condition;
import com.dimidev.marketplace.model.ad.Status;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface AdQueryParamMapper {

    Condition toModel(AdConditionParamDto condition);

    AdConditionParamDto toDto(Condition condition);

    Status toModel(AdStatusParamDto status);

    AdStatusParamDto toDto(Status status);
}
