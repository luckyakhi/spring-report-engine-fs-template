package com.example.reporting;

import com.example.reporting.core.ReportRunnerService;
import com.example.reporting.store.ReportConfigEntity;
import com.example.reporting.store.ReportConfigRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class ReportingApplicationFsTemplateTests {

    @Autowired ReportRunnerService runner;
    @Autowired ReportConfigRepository repo;

    @Test
    void runReport_usingClasspathTemplate_rendersXlsx() throws Exception {
        // Load YAML from resources
        String yaml = new String(
                getClass().getResourceAsStream("/configs/DEMO_ACCOUNTS.yml").readAllBytes()
        );

        ReportConfigEntity e = new ReportConfigEntity();
        e.setReportCode("DEMO-ACCOUNTS");
        e.setVersion("1.1");
        e.setYamlConfig(yaml);
        repo.save(e);

        // Run report (schema.sql + data.sql already set up H2)
        var output = runner.run("DEMO-ACCOUNTS", "1.1",
                java.util.Map.of("asOfDate", java.time.LocalDate.now().toString()));

        assert java.nio.file.Files.exists(output);
        assert java.nio.file.Files.size(output) > 1000;
    }
}
