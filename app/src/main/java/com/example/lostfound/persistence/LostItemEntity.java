package com.example.lostfound.persistence;

import com.example.lostfound.domain.*;
import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "lost_item")
class LostItemEntity {
    @Id
    private UUID id;
    @Column(name = "business_key", nullable = false, unique = true)
    private String businessKey;
    @Column(nullable = false)
    private String status;
    @Column(nullable = false)
    private String title;

    protected LostItemEntity() {}

    LostItemEntity(LostItem item) {
        id = item.id().value();
        businessKey = item.key().value();
        status = item.status().name();
        title = item.title();
    }
    LostItem toDomain() {
        return new LostItem(new LostItemId(id), new LostItemKey(businessKey), LostItemStatus.valueOf(status), title);
    }
}
