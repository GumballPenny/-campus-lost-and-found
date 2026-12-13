package com.example.lostfound.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public record LostItem(LostItemId id, LostItemKey key, LostItemStatus status, String title) {



    public record LostItemId(UUID value) {
        public LostItemId {
            if (value == null) {
                throw new IllegalArgumentException("Lost item ID must not be null");
            }
        }

        public LostItemId(String value) {
            this(parse(value));
        }

        public static LostItemId newId() {
            return new LostItemId(UUID.randomUUID());
        }

        private static UUID parse(String value) {
            if (value == null || value.isBlank()) {
                throw new IllegalArgumentException("Lost item ID must not be null or blank");
            }
            return UUID.fromString(value);
        }
    }

    public record LostItemKey(String value) {
        public LostItemKey {
            if (value == null || value.isBlank()) {
                throw new IllegalArgumentException("Lost item key must not be null or blank");
            }
        }
    }

    public sealed interface LostItemStatus
            permits LostItemStatus.Reported, LostItemStatus.Found, LostItemStatus.Returned {
        LostItemStatus REPORTED = Reported.REPORTED;
        LostItemStatus FOUND = Found.FOUND;
        LostItemStatus RETURNED = Returned.RETURNED;

        String name();

        static LostItemStatus valueOf(String name) {
            return switch (name) {
                case "REPORTED" -> REPORTED;
                case "FOUND" -> FOUND;
                case "RETURNED" -> RETURNED;
                default -> throw new IllegalArgumentException("Unknown lost item status: " + name);
            };
        }

        enum Reported implements LostItemStatus { REPORTED }
        enum Found implements LostItemStatus { FOUND }
        enum Returned implements LostItemStatus { RETURNED }
    }

    // Правила смены статуса

    public static final class LostItemPolicy {
        private LostItemPolicy() {
        }

        public static LostItemStatus move(LostItemStatus from, LostItemStatus to) {
            boolean allowed = from == LostItemStatus.REPORTED && to == LostItemStatus.FOUND
                    || from == LostItemStatus.FOUND && to == LostItemStatus.RETURNED;
            if (!allowed) {
                throw new InvalidLostItemTransition("Transition from " + from + " to " + to + " is forbidden");
            }
            return to;
        }
    }

    public interface LostItemRule {
        void check(LostItemStatus from, LostItemStatus to);
    }

    public static final class TransitionRule implements LostItemRule {
        @Override
        public void check(LostItemStatus from, LostItemStatus to) {
            LostItemPolicy.move(from, to);
        }
    }

    public static final class ReturnedItemIsFinalRule implements LostItemRule {
        @Override
        public void check(LostItemStatus from, LostItemStatus to) {
            if (from == LostItemStatus.RETURNED) {
                throw new InvalidLostItemTransition("A returned item has completed its lifecycle");
            }
        }
    }

    public static final class CompositeLostItemRule implements LostItemRule {
        private final List<LostItemRule> rules;

        public CompositeLostItemRule(List<LostItemRule> rules) {
            this.rules = List.copyOf(rules);
        }

        @Override
        public void check(LostItemStatus from, LostItemStatus to) {
            for (LostItemRule rule : rules) {
                rule.check(from, to);
            }
        }
    }

    // Интерфейсы для базы и внешней проверки

    public interface LostItemRepository {
        void insert(LostItem item);

        int count(LostItemKey key);

        Optional<LostItem> findById(LostItemId id);
    }

    public interface FoundItemRepository {
        Optional<LostItem> findByIdForUpdate(LostItemId id);

        boolean changeStatus(LostItemId id, LostItemStatus from, LostItemStatus to, String actor);
    }

    /** Required external verification before a reported item can be marked found. */
    public interface FoundItemCheck {
        void verify(LostItemId id);
    }

    // Ошибки предметной области

    public static class DuplicateLostItem extends RuntimeException {
        public DuplicateLostItem(String businessKey) {
            super("duplicate lost item: " + businessKey);
        }
    }

    public static class LostItemNotFound extends RuntimeException {
        public LostItemNotFound(String id) {
            super("Lost item not found: " + id);
        }
    }

    public static class InvalidLostItemTransition extends IllegalStateException {
        public InvalidLostItemTransition(String message) {
            super(message);
        }

        public InvalidLostItemTransition() {
            this("lost item cannot move to this status");
        }
    }

    public static class DownstreamRejected extends RuntimeException {
        public DownstreamRejected(String message) {
            super(message);
        }
    }

    public static class DownstreamUnavailable extends RuntimeException {
        public DownstreamUnavailable(String message) {
            super(message);
        }
    }
}
