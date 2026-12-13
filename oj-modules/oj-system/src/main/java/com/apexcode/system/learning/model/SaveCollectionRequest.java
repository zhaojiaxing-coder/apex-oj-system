package com.apexcode.system.learning.model;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@Schema(name = "LearningCollectionDTO")
public class SaveCollectionRequest {
    private Long collectionId;
    private String title;
    private String description;
    private Integer sortOrder;
    private List<Long> questionIds;
}
