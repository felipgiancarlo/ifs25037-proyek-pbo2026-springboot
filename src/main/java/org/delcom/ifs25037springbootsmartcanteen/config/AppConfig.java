package org.delcom.ifs25037springbootsmartcanteen.config;

import org.delcom.ifs25037springbootsmartcanteen.adapter.ai.OpenAiCanteenService;
import org.delcom.ifs25037springbootsmartcanteen.adapter.presenter.WastePresenter;
import org.delcom.ifs25037springbootsmartcanteen.adapter.repository.JdbcUserRepository;
import org.delcom.ifs25037springbootsmartcanteen.adapter.repository.JdbcWasteRecordRepository;
import org.delcom.ifs25037springbootsmartcanteen.adapter.repository.SchemaInitializer;
import org.delcom.ifs25037springbootsmartcanteen.adapter.storage.FileStorage;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.FoodCategory;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.MealSession;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.User;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.WeatherCondition;
import org.delcom.ifs25037springbootsmartcanteen.domain.repository.ICanteenAiService;
import org.delcom.ifs25037springbootsmartcanteen.domain.repository.IUserRepository;
import org.delcom.ifs25037springbootsmartcanteen.domain.repository.IWasteRecordRepository;
import org.delcom.ifs25037springbootsmartcanteen.usecase.AuthUseCase;
import org.delcom.ifs25037springbootsmartcanteen.usecase.UserUseCase;
import org.delcom.ifs25037springbootsmartcanteen.usecase.WasteAiUseCase;
import org.delcom.ifs25037springbootsmartcanteen.usecase.WasteUseCase;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import javax.sql.DataSource;
import java.time.LocalDate;

@Configuration
public class AppConfig {

    @Bean
    public IUserRepository userRepository(DataSource dataSource) {
        SchemaInitializer.initialize(dataSource);
        return new JdbcUserRepository(dataSource);
    }

    @Bean
    public IWasteRecordRepository wasteRecordRepository(DataSource dataSource) {
        SchemaInitializer.initialize(dataSource);
        return new JdbcWasteRecordRepository(dataSource);
    }

    @Bean
    public ICanteenAiService canteenAiService(
            @Value("${app.ai.endpoint:https://delcom.org/api/v1}") String endpoint,
            @Value("${app.ai.api-key:}") String apiKey,
            @Value("${app.ai.model:delcom-gpt}") String model
    ) {
        return new OpenAiCanteenService(endpoint, apiKey, model);
    }

    @Bean
    public FileStorage fileStorage(@Value("${app.upload-dir:uploads}") String uploadDir) {
        return new FileStorage(uploadDir);
    }

    @Bean
    public AuthUseCase authUseCase(IUserRepository userRepository) {
        return new AuthUseCase(userRepository);
    }

    @Bean
    public UserUseCase userUseCase(IUserRepository userRepository) {
        return new UserUseCase(userRepository);
    }

    @Bean
    public WasteUseCase wasteUseCase(IWasteRecordRepository wasteRecordRepository) {
        return new WasteUseCase(wasteRecordRepository);
    }

    @Bean
    public WasteAiUseCase wasteAiUseCase(
            ICanteenAiService canteenAiService,
            IWasteRecordRepository wasteRecordRepository,
            WasteUseCase wasteUseCase
    ) {
        return new WasteAiUseCase(canteenAiService, wasteRecordRepository, wasteUseCase);
    }

    @Bean
    public WastePresenter wastePresenter() {
        return new WastePresenter();
    }

    @Bean
    public ApplicationRunner seedRootAdmin(
            AuthUseCase authUseCase,
            WasteUseCase wasteUseCase,
            IWasteRecordRepository wasteRecordRepository,
            @Value("${app.root-username:admin}") String rootUsername,
            @Value("${app.root-password:admin1234}") String rootPassword
    ) {
        return args -> {
            User admin = authUseCase.ensureRootAdmin(rootUsername, rootPassword);
            if (wasteRecordRepository.findByUserId(admin.getId()).isEmpty()) {
                LocalDate today = LocalDate.now();
                wasteUseCase.createRecord(admin.getId(), "Nasi Goreng Kampung", FoodCategory.MAKANAN_BERAT,
                        MealSession.MAKAN_SIANG, WeatherCondition.HUJAN_DERAS, today.minusDays(2),
                        120, 82, 12000, "Sisa cukup tinggi saat hujan deras siang hari", null);
                wasteUseCase.createRecord(admin.getId(), "Ayam Geprek Sambal Matah", FoodCategory.LAUK_PAUK,
                        MealSession.MAKAN_SIANG, WeatherCondition.CERAH_RAMAI, today.minusDays(1),
                        150, 142, 14000, "Permintaan tinggi saat jam istirahat kuliah", null);
                wasteUseCase.createRecord(admin.getId(), "Sayur Sop Wortel Bakso", FoodCategory.SAYURAN,
                        MealSession.MAKAN_SIANG, WeatherCondition.NORMAL, today.minusDays(1),
                        90, 62, 6000, "Kurangi porsi kuah pada batch kedua", null);
                wasteUseCase.createRecord(admin.getId(), "Pisang Goreng Cokelat", FoodCategory.SNACK,
                        MealSession.SARAPAN, WeatherCondition.NORMAL, today,
                        80, 70, 2500, "Batch pagi cepat habis sebelum pukul 09:30", null);
                wasteUseCase.createRecord(admin.getId(), "Es Teh Manis", FoodCategory.MINUMAN,
                        MealSession.MAKAN_SIANG, WeatherCondition.ACARA_KAMPUS, today,
                        140, 134, 3000, "Laris saat ada seminar mahasiswa di auditorium", null);
            }
        };
    }

    @Bean
    public WebMvcConfigurer uploadsResourceConfigurer(FileStorage fileStorage) {
        String location = fileStorage.getBaseDir().toUri().toString();
        String normalized = location.endsWith("/") ? location : location + "/";
        return new WebMvcConfigurer() {
            @Override
            public void addResourceHandlers(ResourceHandlerRegistry registry) {
                registry.addResourceHandler("/uploads/**")
                        .addResourceLocations(normalized);
            }
        };
    }
}
