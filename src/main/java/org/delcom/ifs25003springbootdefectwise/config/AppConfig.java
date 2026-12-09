package org.delcom.ifs25003springbootdefectwise.config;

import org.delcom.ifs25003springbootdefectwise.adapter.ai.OpenAiCompatibleAiService;
import org.delcom.ifs25003springbootdefectwise.adapter.repository.jdbc.*;
import org.delcom.ifs25003springbootdefectwise.adapter.security.BcryptPasswordHasher;
import org.delcom.ifs25003springbootdefectwise.adapter.storage.LocalFileStorage;
import org.delcom.ifs25003springbootdefectwise.domain.port.AiService;
import org.delcom.ifs25003springbootdefectwise.domain.port.FileStorage;
import org.delcom.ifs25003springbootdefectwise.domain.port.PasswordHasher;
import org.delcom.ifs25003springbootdefectwise.domain.port.TransactionManager;
import org.delcom.ifs25003springbootdefectwise.domain.repository.*;
import org.delcom.ifs25003springbootdefectwise.usecase.ai.AiAnalysisUseCase;
import org.delcom.ifs25003springbootdefectwise.usecase.analytics.DashboardAnalyticsUseCase;
import org.delcom.ifs25003springbootdefectwise.usecase.auth.AuthUseCase;
import org.delcom.ifs25003springbootdefectwise.usecase.auth.UserManagementUseCase;
import org.delcom.ifs25003springbootdefectwise.usecase.correctiveaction.CorrectiveActionUseCase;
import org.delcom.ifs25003springbootdefectwise.usecase.defect.DefectCategoryUseCase;
import org.delcom.ifs25003springbootdefectwise.usecase.inspection.InspectionUseCase;
import org.delcom.ifs25003springbootdefectwise.usecase.product.ProductUseCase;
import org.delcom.ifs25003springbootdefectwise.usecase.production.ProductionBatchUseCase;
import org.delcom.ifs25003springbootdefectwise.usecase.production.ProductionOrderUseCase;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import javax.sql.DataSource;
import java.nio.file.Path;

/**
 * Clean Architecture Composition Root: wires concrete JDBC, security, storage, and AI adapters to domain ports and use cases.
 */
@Configuration
public class AppConfig {

    @Bean
    public JdbcTransactionManager jdbcTransactionManager(DataSource dataSource) {
        return new JdbcTransactionManager(dataSource);
    }

    @Bean
    public JdbcHelper jdbcHelper(JdbcTransactionManager txManager) {
        return new JdbcHelper(txManager);
    }

    @Bean
    public SchemaInitializer schemaInitializer(JdbcHelper jdbcHelper) {
        SchemaInitializer initializer = new SchemaInitializer(jdbcHelper);
        initializer.initialize();
        return initializer;
    }

    @Bean
    public PasswordHasher passwordHasher() {
        return new BcryptPasswordHasher();
    }

    @Bean
    public FileStorage fileStorage(
            @Value("${defectwise.storage.path:./uploads}") String storagePath,
            @Value("${defectwise.storage.max-upload-size-mb:5}") long maxUploadSizeMb
    ) {
        return new LocalFileStorage(Path.of(storagePath), Math.max(1, maxUploadSizeMb) * 1024L * 1024L);
    }

    @Bean
    public AiService aiService(
            @Value("${defectwise.ai.enabled:false}") boolean enabled,
            @Value("${defectwise.ai.endpoint:}") String endpoint,
            @Value("${defectwise.ai.api-key:}") String apiKey,
            @Value("${defectwise.ai.model:gpt-4o-mini}") String model,
            @Value("${defectwise.ai.timeout-seconds:30}") int timeoutSeconds,
            @Value("${defectwise.ai.max-retries:1}") int maxRetries,
            @Value("${defectwise.ai.prompt-version:defectwise-v1}") String promptVersion
    ) {
        return new OpenAiCompatibleAiService(enabled, endpoint, apiKey, model, timeoutSeconds, maxRetries, promptVersion);
    }

    @Bean
    public UserRepository userRepository(JdbcHelper jdbc, SchemaInitializer schemaInitializer) {
        return new JdbcUserRepository(jdbc);
    }

    @Bean
    public ProductRepository productRepository(JdbcHelper jdbc, SchemaInitializer schemaInitializer) {
        return new JdbcProductRepository(jdbc);
    }

    @Bean
    public ProductionOrderRepository productionOrderRepository(JdbcHelper jdbc, SchemaInitializer schemaInitializer) {
        return new JdbcProductionOrderRepository(jdbc);
    }

    @Bean
    public ProductionBatchRepository productionBatchRepository(JdbcHelper jdbc, SchemaInitializer schemaInitializer) {
        return new JdbcProductionBatchRepository(jdbc);
    }

    @Bean
    public DefectCategoryRepository defectCategoryRepository(JdbcHelper jdbc, SchemaInitializer schemaInitializer) {
        return new JdbcDefectCategoryRepository(jdbc);
    }

    @Bean
    public InspectionRepository inspectionRepository(JdbcHelper jdbc, SchemaInitializer schemaInitializer) {
        return new JdbcInspectionRepository(jdbc);
    }

    @Bean
    public InspectionFindingRepository inspectionFindingRepository(JdbcHelper jdbc, SchemaInitializer schemaInitializer) {
        return new JdbcInspectionFindingRepository(jdbc);
    }

    @Bean
    public CorrectiveActionRepository correctiveActionRepository(JdbcHelper jdbc, SchemaInitializer schemaInitializer) {
        return new JdbcCorrectiveActionRepository(jdbc);
    }

    @Bean
    public AiAnalysisRepository aiAnalysisRepository(JdbcHelper jdbc, SchemaInitializer schemaInitializer) {
        return new JdbcAiAnalysisRepository(jdbc);
    }

    @Bean
    public ActivityLogRepository activityLogRepository(JdbcHelper jdbc, SchemaInitializer schemaInitializer) {
        return new JdbcActivityLogRepository(jdbc);
    }

    @Bean
    public AnalyticsRepository analyticsRepository(JdbcHelper jdbc, SchemaInitializer schemaInitializer) {
        return new JdbcAnalyticsRepository(jdbc);
    }

    @Bean
    public DataSeeder dataSeeder(
            UserRepository userRepository,
            DefectCategoryRepository defectCategoryRepository,
            ProductRepository productRepository,
            ProductionOrderRepository orderRepository,
            ProductionBatchRepository batchRepository,
            PasswordHasher passwordHasher,
            @Value("${defectwise.root.username:admin}") String rootUsername,
            @Value("${defectwise.root.password:}") String rootPassword,
            @Value("${defectwise.root.full-name:System Administrator}") String rootFullName,
            @Value("${defectwise.seed-demo-data:false}") boolean seedDemoData
    ) {
        DataSeeder seeder = new DataSeeder(userRepository, defectCategoryRepository, productRepository,
                orderRepository, batchRepository, passwordHasher, rootUsername, rootPassword, rootFullName, seedDemoData);
        seeder.seed();
        return seeder;
    }

    @Bean
    public AuthUseCase authUseCase(
            UserRepository userRepository,
            PasswordHasher passwordHasher,
            FileStorage fileStorage,
            ActivityLogRepository activityLogRepository,
            @Value("${defectwise.allow-self-registration:true}") boolean allowSelfRegistration
    ) {
        return new AuthUseCase(userRepository, passwordHasher, fileStorage, activityLogRepository, allowSelfRegistration);
    }

    @Bean
    public UserManagementUseCase userManagementUseCase(
            UserRepository userRepository,
            PasswordHasher passwordHasher,
            ActivityLogRepository activityLogRepository
    ) {
        return new UserManagementUseCase(userRepository, passwordHasher, activityLogRepository);
    }

    @Bean
    public ProductUseCase productUseCase(
            ProductRepository productRepository,
            ProductionOrderRepository orderRepository,
            ActivityLogRepository activityLogRepository
    ) {
        return new ProductUseCase(productRepository, orderRepository, activityLogRepository);
    }

    @Bean
    public DefectCategoryUseCase defectCategoryUseCase(
            DefectCategoryRepository categoryRepository,
            ActivityLogRepository activityLogRepository
    ) {
        return new DefectCategoryUseCase(categoryRepository, activityLogRepository);
    }

    @Bean
    public ProductionOrderUseCase productionOrderUseCase(
            ProductionOrderRepository orderRepository,
            ProductRepository productRepository,
            ProductionBatchRepository batchRepository,
            ActivityLogRepository activityLogRepository
    ) {
        return new ProductionOrderUseCase(orderRepository, productRepository, batchRepository, activityLogRepository);
    }

    @Bean
    public ProductionBatchUseCase productionBatchUseCase(
            ProductionBatchRepository batchRepository,
            ProductionOrderRepository orderRepository,
            InspectionRepository inspectionRepository,
            ActivityLogRepository activityLogRepository
    ) {
        return new ProductionBatchUseCase(batchRepository, orderRepository, inspectionRepository, activityLogRepository);
    }

    @Bean
    public InspectionUseCase inspectionUseCase(
            InspectionRepository inspectionRepository,
            InspectionFindingRepository findingRepository,
            ProductionBatchRepository batchRepository,
            DefectCategoryRepository categoryRepository,
            FileStorage fileStorage,
            TransactionManager transactionManager,
            ActivityLogRepository activityLogRepository
    ) {
        return new InspectionUseCase(inspectionRepository, findingRepository, batchRepository,
                categoryRepository, fileStorage, transactionManager, activityLogRepository);
    }

    @Bean
    public CorrectiveActionUseCase correctiveActionUseCase(
            CorrectiveActionRepository actionRepository,
            InspectionRepository inspectionRepository,
            InspectionFindingRepository findingRepository,
            UserRepository userRepository,
            ActivityLogRepository activityLogRepository
    ) {
        return new CorrectiveActionUseCase(actionRepository, inspectionRepository, findingRepository,
                userRepository, activityLogRepository);
    }

    @Bean
    public DashboardAnalyticsUseCase dashboardAnalyticsUseCase(
            AnalyticsRepository analyticsRepository,
            InspectionRepository inspectionRepository,
            DatabaseConfig databaseConfig
    ) {
        return new DashboardAnalyticsUseCase(analyticsRepository, inspectionRepository, databaseConfig.getAppZoneId());
    }

    @Bean
    public WebMvcConfigurer uploadsResourceConfigurer(
            @Value("${defectwise.storage.path:./uploads}") String storagePath
    ) {
        String location = Path.of(storagePath).toAbsolutePath().normalize().toUri().toString();
        return new WebMvcConfigurer() {
            @Override
            public void addResourceHandlers(ResourceHandlerRegistry registry) {
                registry.addResourceHandler("/uploads/**")
                        .addResourceLocations(location);
            }
        };
    }

    @Bean
    public AiAnalysisUseCase aiAnalysisUseCase(
            AiService aiService,
            AiAnalysisRepository aiAnalysisRepository,
            InspectionRepository inspectionRepository,
            InspectionFindingRepository findingRepository,
            ProductionBatchRepository batchRepository,
            ProductionOrderRepository orderRepository,
            ProductRepository productRepository,
            DefectCategoryRepository categoryRepository,
            DashboardAnalyticsUseCase analyticsUseCase,
            ActivityLogRepository activityLogRepository
    ) {
        return new AiAnalysisUseCase(aiService, aiAnalysisRepository, inspectionRepository, findingRepository,
                batchRepository, orderRepository, productRepository, categoryRepository, analyticsUseCase, activityLogRepository);
    }
}
