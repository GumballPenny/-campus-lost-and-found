package com.example.lostfound.persistence;

import com.example.lostfound.domain.LostItem.FoundItemRepository;
import com.example.lostfound.domain.LostItem;
import com.example.lostfound.domain.LostItem.LostItemId;
import com.example.lostfound.domain.LostItem.LostItemKey;
import com.example.lostfound.domain.LostItem.LostItemRepository;
import com.example.lostfound.domain.LostItem.LostItemStatus;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class LostItemJpa implements LostItemRepository, FoundItemRepository {
    private final EntityManager entityManager;

    public LostItemJpa(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public void insert(LostItem item) {
        entityManager.persist(new LostItemEntity(item));
        entityManager.flush();
    }

    @Override
    public int count(LostItemKey key) {
        return entityManager.createQuery("select count(i) from LostItemEntity i where i.businessKey = :key", Long.class)
                .setParameter("key", key.value()).getSingleResult().intValue();
    }

    @Override
    public Optional<LostItem> findById(LostItemId id) {
        return Optional.ofNullable(entityManager.find(LostItemEntity.class, id.value()))
                .map(LostItemEntity::toDomain);
    }

    @Override
    public Optional<LostItem> findByIdForUpdate(LostItemId id) {
        return Optional.ofNullable(entityManager.find(LostItemEntity.class, id.value(), LockModeType.PESSIMISTIC_WRITE))
                .map(LostItemEntity::toDomain);
    }

    @Override
    public boolean changeStatus(LostItemId id, LostItemStatus from, LostItemStatus to, String actor) {
        int changed = entityManager.createQuery("update LostItemEntity i set i.status = :to where i.id = :id and i.status = :from")
                .setParameter("to", to.name()).setParameter("from", from.name())
                .setParameter("id", id.value()).executeUpdate();
        if (changed != 1) return false;
        recordEvent(id, from, to, actor);
        entityManager.clear();
        return true;
    }

    private void recordEvent(LostItemId id, LostItemStatus from, LostItemStatus to, String actor) {
        entityManager.createNativeQuery("""
                insert into lost_item_event(item_id, actor, from_status, to_status)
                values (:id, :actor, :from, :to)
                """)
                .setParameter("id", id.value())
                .setParameter("actor", actor)
                .setParameter("from", from.name())
                .setParameter("to", to.name())
                .executeUpdate();
    }
}
