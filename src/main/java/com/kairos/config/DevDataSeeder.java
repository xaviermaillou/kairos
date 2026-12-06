package com.kairos.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

@Component
@Profile("dev")
public class DevDataSeeder implements ApplicationRunner {

    private static final UUID USER_ID = UUID.fromString(
            "10000000-0000-0000-0000-000000000001"
    );
    private static final UUID COMPANY_ID = UUID.fromString(
            "20000000-0000-0000-0000-000000000001"
    );
    private static final UUID JOB_OFFER_ID = UUID.fromString(
            "30000000-0000-0000-0000-000000000001"
    );
    private static final UUID SNAPSHOT_ID = UUID.fromString(
            "40000000-0000-0000-0000-000000000001"
    );
    private static final UUID APPLICATION_ID = UUID.fromString(
            "50000000-0000-0000-0000-000000000001"
    );
    private static final UUID SECOND_APPLICATION_ID = UUID.fromString(
            "50000000-0000-0000-0000-000000000002"
    );
    private static final UUID THIRD_APPLICATION_ID = UUID.fromString(
            "50000000-0000-0000-0000-000000000003"
    );
    private static final UUID APPLICATION_STEP_ID = UUID.fromString(
            "60000000-0000-0000-0000-000000000001"
    );
    private static final OffsetDateTime CREATED_AT = OffsetDateTime.ofInstant(
            Instant.parse("2026-11-07T09:00:00Z"),
            ZoneOffset.UTC
    );

    private record DemoOffer(int id, String title, String workArrangement, String description) {}

    private record DemoCompany(
            int id, String name, String location, List<DemoOffer> offers
    ) {}

    private static final List<DemoCompany> DEMO_COMPANIES = List.of(
            new DemoCompany(2, "Sureau Fintech", "Luxembourg", List.of(
                    new DemoOffer(2, "Développeur Java / Spring", "HYBRID",
                            "Développer les services de paiement et de rapprochement bancaire."),
                    new DemoOffer(3, "Analyste fraude", "ONSITE",
                            "Analyser les transactions suspectes et affiner les règles de détection.")
            )),
            new DemoCompany(3, "Forge Solaire", "Esch-sur-Alzette, Luxembourg", List.of(
                    new DemoOffer(4, "Ingénieur systèmes embarqués", "ONSITE",
                            "Développer le logiciel de pilotage d’installations photovoltaïques."),
                    new DemoOffer(5, "Chef de projet énergie", "HYBRID",
                            "Coordonner le déploiement des installations chez les clients industriels.")
            )),
            new DemoCompany(4, "Orbite Studio", "Bruxelles, Belgique", List.of(
                    new DemoOffer(6, "Product Designer", "HYBRID",
                            "Mener des recherches utilisateurs et concevoir les parcours d’un outil collaboratif."),
                    new DemoOffer(7, "Développeur frontend", "REMOTE",
                            "Construire des interfaces accessibles et maintenir les composants partagés.")
            )),
            new DemoCompany(5, "Méridien Logistique", "Liège, Belgique", List.of(
                    new DemoOffer(8, "Ingénieur données", "HYBRID",
                            "Fiabiliser les pipelines de suivi des stocks et des livraisons."),
                    new DemoOffer(9, "Responsable opérations", "ONSITE",
                            "Organiser la capacité des entrepôts et suivre les délais de préparation.")
            )),
            new DemoCompany(6, "Chouette Santé", "Nancy, France", List.of(
                    new DemoOffer(10, "Ingénieur QA", "HYBRID",
                            "Automatiser les scénarios de réservation et de gestion des rendez-vous."),
                    new DemoOffer(11, "Chargé de support logiciel", "REMOTE",
                            "Accompagner les cabinets dans la prise en main du logiciel de planning.")
            )),
            new DemoCompany(7, "Écluse Cloud", "Metz, France", List.of(
                    new DemoOffer(12, "Site Reliability Engineer", "REMOTE",
                            "Améliorer l’observabilité et la résilience d’une plateforme hébergée."),
                    new DemoOffer(13, "Ingénieur plateforme", "HYBRID",
                            "Simplifier le déploiement des services et leurs environnements de test.")
            )),
            new DemoCompany(8, "Mésange Automates", "Strasbourg, France", List.of(
                    new DemoOffer(14, "Technicien robotique", "ONSITE",
                            "Assembler, calibrer et tester les robots de l’atelier."),
                    new DemoOffer(15, "Développeur C++", "HYBRID",
                            "Intégrer les données des capteurs au logiciel de navigation.")
            )),
            new DemoCompany(9, "Atlas Formation", "Lille, France", List.of(
                    new DemoOffer(16, "Concepteur pédagogique", "REMOTE",
                            "Créer des parcours de formation pour des équipes techniques."),
                    new DemoOffer(17, "Responsable produit", "HYBRID",
                            "Prioriser les améliorations de la plateforme avec les formateurs.")
            )),
            new DemoCompany(10, "Boussole Assurance", "Luxembourg", List.of(
                    new DemoOffer(18, "Business Analyst", "HYBRID",
                            "Cartographier les parcours de déclaration et de traitement des sinistres."),
                    new DemoOffer(19, "Ingénieur sécurité", "ONSITE",
                            "Intégrer des contrôles de sécurité aux environnements applicatifs.")
            )),
            new DemoCompany(11, "Canopée Mobilité", "Namur, Belgique", List.of(
                    new DemoOffer(20, "Développeur mobile", "REMOTE",
                            "Développer les parcours de recherche d’itinéraires et d’achat de billets."),
                    new DemoOffer(21, "Analyste mobilité", "HYBRID",
                            "Mesurer la fréquentation et repérer les ruptures de correspondance.")
            ))
    );

    private final JdbcClient jdbcClient;

    public DevDataSeeder(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments arguments) {
        seedUser();
        seedCompany(COMPANY_ID, "Kairos Labs", "https://example.com");
        seedJobOffer(JOB_OFFER_ID, COMPANY_ID);
        seedJobOfferSnapshot(SNAPSHOT_ID, JOB_OFFER_ID, "Luxembourg",
                new DemoOffer(1, "Backend Java Developer", "HYBRID", "Build and maintain the Kairos backend."),
                CREATED_AT);
        seedOfferCatalog();
        seedApplication(APPLICATION_ID, CREATED_AT, "CAREER_PAGE", "SENT");
        seedApplication(
                SECOND_APPLICATION_ID,
                CREATED_AT.minusDays(7),
                "LINKEDIN",
                "ONGOING"
        );
        seedApplication(
                THIRD_APPLICATION_ID,
                CREATED_AT.minusDays(14),
                "REFERRAL",
                "ARCHIVED"
        );
        seedApplicationStep();
    }

    private void seedUser() {
        jdbcClient.sql("""
                        INSERT INTO users (id, contact_email)
                        VALUES (:id, :contactEmail)
                        ON CONFLICT (id) DO NOTHING
                        """)
                .param("id", USER_ID)
                .param("contactEmail", "demo@kairos.com")
                .update();
    }

    private void seedOfferCatalog() {
        for (DemoCompany company : DEMO_COMPANIES) {
            UUID companyId = demoId(2, company.id());
            seedCompany(companyId, company.name(), null);
            for (DemoOffer offer : company.offers()) {
                UUID offerId = demoId(3, offer.id());
                seedJobOffer(offerId, companyId);
                seedJobOfferSnapshot(demoId(4, offer.id()), offerId,
                        company.location(), offer, CREATED_AT.plusDays(offer.id() - 1L));
            }
        }
    }

    private static UUID demoId(int entityType, int id) {
        return new UUID((long) entityType << 60, id);
    }

    private void seedCompany(UUID id, String name, String website) {
        jdbcClient.sql("""
                        INSERT INTO companies (id, name, website)
                        VALUES (:id, :name, :website)
                        ON CONFLICT (id) DO NOTHING
                        """)
                .param("id", id)
                .param("name", name)
                .param("website", website)
                .update();
    }

    private void seedJobOffer(UUID id, UUID companyId) {
        jdbcClient.sql("""
                        INSERT INTO job_offers (id, company_id)
                        VALUES (:id, :companyId)
                        ON CONFLICT (id) DO NOTHING
                        """)
                .param("id", id)
                .param("companyId", companyId)
                .update();
    }

    private void seedJobOfferSnapshot(
            UUID id, UUID offerId, String location,
            DemoOffer offer, OffsetDateTime capturedAt
    ) {
        jdbcClient.sql("""
                        INSERT INTO job_offer_snapshots (
                            id,
                            job_offer_id,
                            title,
                            content,
                            location,
                            work_arrangement,
                            captured_at
                        ) VALUES (
                            :id,
                            :jobOfferId,
                            :title,
                            :content,
                            :location,
                            :workArrangement,
                            :capturedAt
                        )
                        ON CONFLICT (id) DO NOTHING
                        """)
                .param("id", id)
                .param("jobOfferId", offerId)
                .param("title", offer.title())
                .param("content", offer.description())
                .param("location", location)
                .param("workArrangement", offer.workArrangement())
                .param("capturedAt", capturedAt)
                .update();
    }

    private void seedApplication(
            UUID applicationId,
            OffsetDateTime sentAt,
            String channel,
            String status
    ) {
        jdbcClient.sql("""
                        INSERT INTO applications (
                            id,
                            user_id,
                            job_offer_snapshot_id,
                            sent_at,
                            channel,
                            status
                        ) VALUES (
                            :id,
                            :userId,
                            :jobOfferSnapshotId,
                            :sentAt,
                            :channel,
                            :status
                        )
                        ON CONFLICT (id) DO NOTHING
                        """)
                .param("id", applicationId)
                .param("userId", USER_ID)
                .param("jobOfferSnapshotId", SNAPSHOT_ID)
                .param("sentAt", sentAt)
                .param("channel", channel)
                .param("status", status)
                .update();
    }

    private void seedApplicationStep() {
        jdbcClient.sql("""
                        INSERT INTO application_steps (
                            id,
                            application_id,
                            type,
                            title,
                            objective,
                            format,
                            scheduled_at,
                            participants,
                            practical_information,
                            preparation_notes,
                            status
                        ) VALUES (
                            :id,
                            :applicationId,
                            :type,
                            :title,
                            :objective,
                            :format,
                            :scheduledAt,
                            CAST(:participants AS JSONB),
                            :practicalInformation,
                            :preparationNotes,
                            :status
                        )
                        ON CONFLICT (id) DO NOTHING
                        """)
                .param("id", APPLICATION_STEP_ID)
                .param("applicationId", APPLICATION_ID)
                .param("type", "INTERVIEW")
                .param("title", "HR interview")
                .param("objective", "Discuss the role and mutual expectations.")
                .param("format", "VIDEO_CALL")
                .param("scheduledAt", CREATED_AT.plusDays(3))
                .param("participants", "[\"Alice Recruiter\"]")
                .param("practicalInformation", "Video link sent by email.")
                .param("preparationNotes", "Prepare a concise career overview.")
                .param("status", "SCHEDULED")
                .update();
    }
}
