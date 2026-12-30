package com.hospital.stoma.modules.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hospital.stoma.modules.entity.PatientCancellationRequest;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PatientCancellationRequestMapper extends BaseMapper<PatientCancellationRequest> {
}
