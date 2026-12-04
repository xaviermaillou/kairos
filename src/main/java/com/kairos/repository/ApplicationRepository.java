package com.kairos.repository;

import com.kairos.domain.Application;
import com.kairos.domain.Application.ApplicationResult;
import com.kairos.domain.Application.ApplicationStatus;
import com.kairos.domain.JobOfferSnapshot;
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
public class ApplicationRepository {

    private final JdbcClient jdbcClient;

    public ApplicationRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public Optional<Application> findById(UUID id) {
        return jdbcClient.sql(applicationSelect() + " WHERE a.id = :id AND a.deleted_at IS NULL")
                .param("id", id)
                .query(this::mapApplication)
                .optional();
    }

    public List<Application> findAll() {
        return jdbcClient.sql(applicationSelect() + " WHERE a.deleted_at IS NULL ORDER BY a.sent_at DESC")
                .query(this::mapApplication)
                .list();
    }

    public boolean delete(UUID id) {
        return jdbcClient.sql("UPDATE applications SET deleted_at = CURRENT_TIMESTAMP WHERE id = :id AND deleted_at IS NULL")
                .param("id", id).update() == 1;
    }

    public boolean userExists(UUID userId) {
        return jdbcClient.sql("SELECT EXISTS (SELECT 1 FROM users WHERE id = :id)")
                .param("id", userId).query(Boolean.class).single();
    }

    public boolean snapshotExists(UUID snapshotId) {
        return jdbcClient.sql("SELECT EXISTS (SELECT 1 FROM job_offer_snapshots WHERE id = :id)")
                .param("id", snapshotId).query(Boolean.class).single();
    }

    public Application create(UUID id, UUID userId, UUID snapshotId, java.time.Instant sentAt, String channel) {
        jdbcClient.sql("""
                INSERT INTO applications (id, user_id, job_offer_snapshot_id, sent_at, channel, status)
                VALUES (:id, :userId, :snapshotId, :sentAt, :channel, 'SENT')
                """)
                .param("id", id)
                .param("userId", userId)
                .param("snapshotId", snapshotId)
                .param("sentAt", OffsetDateTime.ofInstant(sentAt, ZoneOffset.UTC))
                .param("channel", channel)
                .update();
        return findById(id).orElseThrow();
    }

    private String applicationSelect() {
        return """
                        SELECT a.id,
                               a.user_id,
                               a.sent_at,
                               a.channel,
                               a.status,
                               a.result,
                               snapshot.id AS snapshot_id,
                               snapshot.job_offer_id,
                               snapshot.title AS offer_title,
                               snapshot.company_name AS offer_company_name,
                               snapshot.content AS offer_content,
                               snapshot.location AS offer_location,
                               snapshot.country AS offer_country,
                               snapshot.work_arrangement AS offer_work_arrangement,
                               snapshot.captured_at
                        FROM applications a
                        JOIN job_offer_snapshots snapshot
                          ON snapshot.id = a.job_offer_snapshot_id
                        """;
    }

    private Application mapApplication(ResultSet resultSet, int rowNumber) throws SQLException {
        return new Application(
                resultSet.getObject("id", UUID.class),
                resultSet.getObject("user_id", UUID.class),
                resultSet.getObject("sent_at", OffsetDateTime.class).toInstant(),
                resultSet.getString("channel"),
                ApplicationStatus.valueOf(resultSet.getString("status")),
                resultSet.getString("result") == null
                        ? null
                        : ApplicationResult.valueOf(resultSet.getString("result")),
                new JobOfferSnapshot(
                        resultSet.getObject("snapshot_id", UUID.class),
                        resultSet.getObject("job_offer_id", UUID.class),
                        resultSet.getString("offer_title"),
                        resultSet.getString("offer_company_name"),
                        resultSet.getString("offer_content"),
                        resultSet.getString("offer_location"),
                        resultSet.getString("offer_country"),
                        resultSet.getString("offer_work_arrangement"),
                        resultSet.getObject("captured_at", OffsetDateTime.class).toInstant()
                )
        );
    }

    public Application save(Application application) {
        jdbcClient.sql("""
                        INSERT INTO applications (
                            id,
                            user_id,
                            job_offer_snapshot_id,
                            sent_at,
                            channel,
                            status,
                            result
                        ) VALUES (
                            :id,
                            :userId,
                            :jobOfferSnapshotId,
                            :sentAt,
                            :channel,
                            :status,
                            :result
                        )
                        ON CONFLICT (id) DO UPDATE SET
                            user_id = EXCLUDED.user_id,
                            job_offer_snapshot_id = EXCLUDED.job_offer_snapshot_id,
                            sent_at = EXCLUDED.sent_at,
                            channel = EXCLUDED.channel,
                            status = EXCLUDED.status,
                            result = EXCLUDED.result
                        """)
                .param("id", application.id())
                .param("userId", application.userId())
                .param("jobOfferSnapshotId", application.offerSnapshot().id())
                .param(
                        "sentAt",
                        OffsetDateTime.ofInstant(application.sentAt(), ZoneOffset.UTC)
                )
                .param("channel", application.channel())
                .param("status", application.status().name())
                .param(
                        "result",
                        application.result() == null ? null : application.result().name(),
                        Types.VARCHAR
                )
                .update();

        return application;
    }
}
