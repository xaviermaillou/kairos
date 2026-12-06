package com.kairos.repository;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kairos.domain.ApplicationEvent;
import com.kairos.domain.ApplicationEvent.ApplicationEventDetails;
import com.kairos.domain.ApplicationEvent.ApplicationEventStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class ApplicationEventRepository {
    private static final String SELECT_EVENTS = """
            SELECT id, application_id, change_type, change_payload, status, created_at, decided_at
            FROM application_events
            """;

    private final JdbcClient jdbcClient;
    private final ObjectMapper objectMapper;

    public ApplicationEventRepository(JdbcClient jdbcClient, ObjectMapper objectMapper) {
        this.jdbcClient = jdbcClient;
        this.objectMapper = objectMapper;
    }

    public List<ApplicationEvent> findAll() {
        return jdbcClient.sql(SELECT_EVENTS + " ORDER BY created_at DESC, id DESC")
                .query(this::mapEvent)
                .list();
    }

    public Optional<ApplicationEvent> findById(UUID id) {
        return jdbcClient.sql(SELECT_EVENTS + " WHERE id = :id")
                .param("id", id)
                .query(this::mapEvent)
                .optional();
    }

    public boolean delete(UUID id) {
        return jdbcClient.sql("DELETE FROM application_events WHERE id = :id")
                .param("id", id)
                .update() == 1;
    }

    public ApplicationEvent save(ApplicationEvent event) {
        jdbcClient.sql("""
                        INSERT INTO application_events (
                            id,
                            application_id,
                            change_type,
                            change_payload,
                            status,
                            created_at,
                            decided_at
                        ) VALUES (
                            :id,
                            :applicationId,
                            :changeType,
                            CAST(:changePayload AS JSONB),
                            :status,
                            :createdAt,
                            :decidedAt
                        )
                        ON CONFLICT (id) DO UPDATE SET
                            status = EXCLUDED.status,
                            decided_at = EXCLUDED.decided_at
                        """)
                .param("id", event.id())
                .param("applicationId", event.applicationId())
                .param("changeType", changeType(event.details()))
                .param("changePayload", serialize(event.details()))
                .param("status", event.status().name())
                .param(
                        "createdAt",
                        OffsetDateTime.ofInstant(event.createdAt(), ZoneOffset.UTC)
                )
                .param(
                        "decidedAt",
                        event.decidedAt() == null
                                ? null
                                : OffsetDateTime.ofInstant(event.decidedAt(), ZoneOffset.UTC),
                        Types.TIMESTAMP_WITH_TIMEZONE
                )
                .update();

        return event;
    }

    private ApplicationEvent mapEvent(ResultSet row, int rowNumber) throws SQLException {
        UUID id = row.getObject("id", UUID.class);
        String changeType = row.getString("change_type");
        Class<? extends ApplicationEventDetails> detailsType = switch (changeType) {
            case "APPLICATION_DELETED" -> ApplicationEvent.ApplicationDeleted.class;
            case "STATUS_CHANGED" -> ApplicationEvent.StatusChanged.class;
            case "RESULT_CHANGED" -> ApplicationEvent.ResultChanged.class;
            case "STEP_ADDED" -> ApplicationEvent.StepAdded.class;
            case "STEP_REMOVED" -> ApplicationEvent.StepRemoved.class;
            case "STEP_CHANGED" -> ApplicationEvent.StepChanged.class;
            default -> throw new SQLException("Unknown change type " + changeType + " for event " + id);
        };
        OffsetDateTime decidedAt = row.getObject("decided_at", OffsetDateTime.class);
        try {
            return new ApplicationEvent(
                    id,
                    row.getObject("application_id", UUID.class),
                    objectMapper.readValue(row.getString("change_payload"), detailsType),
                    ApplicationEventStatus.valueOf(row.getString("status")),
                    row.getObject("created_at", OffsetDateTime.class).toInstant(),
                    decidedAt == null ? null : decidedAt.toInstant()
            );
        } catch (JsonProcessingException exception) {
            throw new ApplicationEventPersistenceException("Could not deserialize application event " + id, exception);
        }
    }

    private String changeType(ApplicationEventDetails details) {
        return switch (details) {
            case ApplicationEvent.ApplicationDeleted ignored -> "APPLICATION_DELETED";
            case ApplicationEvent.StatusChanged ignored -> "STATUS_CHANGED";
            case ApplicationEvent.ResultChanged ignored -> "RESULT_CHANGED";
            case ApplicationEvent.StepAdded ignored -> "STEP_ADDED";
            case ApplicationEvent.StepRemoved ignored -> "STEP_REMOVED";
            case ApplicationEvent.StepChanged ignored -> "STEP_CHANGED";
        };
    }

    private String serialize(ApplicationEventDetails details) {
        try {
            return objectMapper.writeValueAsString(details);
        } catch (JsonProcessingException exception) {
            throw new ApplicationEventPersistenceException(
                    "Could not serialize application event",
                    exception
            );
        }
    }
}
