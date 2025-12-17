package kz.rssession.storageservice.mapper;

import kz.rssession.commons.dto.storage.FileObjectResponseDto;
import kz.rssession.storageservice.entity.FileObjectEntity;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface FileObjectMapper {

    FileObjectResponseDto toDto(FileObjectEntity entity);
}

