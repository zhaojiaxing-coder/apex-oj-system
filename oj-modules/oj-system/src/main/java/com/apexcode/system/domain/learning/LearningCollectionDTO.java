package com.apexcode.system.domain.learning;

import lombok.Getter;
import lombok.Setter;
import java.util.List;

@Getter @Setter
public class LearningCollectionDTO {
    private Long collectionId;
    private String title;
    private String description;
    private Integer sortOrder;
    private List<Long> questionIds;
}
