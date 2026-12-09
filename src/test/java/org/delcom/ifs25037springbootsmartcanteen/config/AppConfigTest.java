package org.delcom.ifs25037springbootsmartcanteen.config;

import org.delcom.ifs25037springbootsmartcanteen.adapter.presenter.WastePresenter;
import org.delcom.ifs25037springbootsmartcanteen.adapter.storage.FileStorage;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.User;
import org.delcom.ifs25037springbootsmartcanteen.domain.repository.ICanteenAiService;
import org.delcom.ifs25037springbootsmartcanteen.domain.repository.IUserRepository;
import org.delcom.ifs25037springbootsmartcanteen.domain.repository.IWasteRecordRepository;
import org.delcom.ifs25037springbootsmartcanteen.usecase.AuthUseCase;
import org.delcom.ifs25037springbootsmartcanteen.usecase.UserUseCase;
import org.delcom.ifs25037springbootsmartcanteen.usecase.WasteAiUseCase;
import org.delcom.ifs25037springbootsmartcanteen.usecase.WasteUseCase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.mock.web.MockServletContext;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AppConfigTest {

    @Test
    void testAppConfigBeansAndWebMvcConfigurer(@TempDir Path tempDir) throws Exception {
        DriverManagerDataSource ds = new DriverManagerDataSource(
                "jdbc:h2:mem:smartcanteen_cfg_" + System.nanoTime() + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
                "sa",
                ""
        );
        ds.setDriverClassName("org.h2.Driver");

        AppConfig config = new AppConfig();
        IUserRepository userRepo = config.userRepository(ds);
        IWasteRecordRepository wasteRepo = config.wasteRecordRepository(ds);
        ICanteenAiService aiService = config.canteenAiService("https://delcom.org/api/v1", "test-key", "delcom-gpt");
        FileStorage existingStorage = config.fileStorage(tempDir.toString());
        AuthUseCase authUseCase = config.authUseCase(userRepo);
        UserUseCase userUseCase = config.userUseCase(userRepo);
        WasteUseCase wasteUseCase = config.wasteUseCase(wasteRepo);
        WasteAiUseCase wasteAiUseCase = config.wasteAiUseCase(aiService, wasteRepo, wasteUseCase);
        WastePresenter presenter = config.wastePresenter();

        assertNotNull(userUseCase);
        assertNotNull(wasteAiUseCase);
        assertNotNull(presenter);

        ApplicationRunner runner = config.seedRootAdmin(authUseCase, wasteUseCase, wasteRepo, "admin", "admin1234");
        runner.run(new DefaultApplicationArguments());
        User admin = userRepo.findByUsername("admin").orElseThrow();
        assertEquals(5, wasteRepo.findByUserId(admin.getId()).size());

        // Re-running does not duplicate seeded sample waste records
        runner.run(new DefaultApplicationArguments());
        assertEquals(5, wasteRepo.findByUserId(admin.getId()).size());

        // Existing directory URI ends with "/"
        GenericApplicationContext ctx = new GenericApplicationContext();
        ctx.refresh();
        MockServletContext servletContext = new MockServletContext();

        WebMvcConfigurer configurer1 = config.uploadsResourceConfigurer(existingStorage);
        ResourceHandlerRegistry reg1 = new ResourceHandlerRegistry(ctx, servletContext);
        configurer1.addResourceHandlers(reg1);
        assertTrue(reg1.hasMappingForPattern("/uploads/**"));

        // Non-existent directory URI does not end with "/"
        Path nonExistent = tempDir.resolve("not-created-yet");
        Files.deleteIfExists(nonExistent);
        FileStorage nonExistentStorage = config.fileStorage(nonExistent.toString());
        WebMvcConfigurer configurer2 = config.uploadsResourceConfigurer(nonExistentStorage);
        ResourceHandlerRegistry reg2 = new ResourceHandlerRegistry(ctx, servletContext);
        configurer2.addResourceHandlers(reg2);
        assertTrue(reg2.hasMappingForPattern("/uploads/**"));
    }
}
