package org.delcom.ifs25037springbootsmartcanteen;

import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.springframework.boot.SpringApplication;

class AppMainTest {

    @Test
    void mainLoadsDotEnvThenStartsSpringApplication() {
        String[] args = {"--spring.profiles.active=test"};

        try (MockedStatic<DotEnv> dotEnv = Mockito.mockStatic(DotEnv.class);
             MockedStatic<SpringApplication> spring = Mockito.mockStatic(SpringApplication.class)) {
            App.main(args);

            dotEnv.verify(DotEnv::load);
            spring.verify(() -> SpringApplication.run(App.class, args));
        }
    }
}
