package com.apexcode.system.domain.learning;

import lombok.Getter;
import lombok.Setter;
import java.util.List;

@Getter
@Setter
public class CollectionAdminView {
    private String collectionId;
    private String title;
    private String description;
    private Integer publishStatus;
    private Integer sortOrder;
    private int questionCount;
    private List<String> questionIds;
}
