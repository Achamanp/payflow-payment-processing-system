package com.payflow.mapper;

import com.payflow.dto.response.TenantResponse;
import com.payflow.entity.Tenant;

@org.mapstruct.Mapper(componentModel = "spring")
public interface TenantMapper {

  TenantResponse summary(Tenant tenant);
}
