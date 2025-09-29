package com.example.reporting.core;

import com.example.reporting.domain.ReportDefinition;
import com.example.reporting.store.ReportConfigEntity;
import com.example.reporting.store.ReportConfigRepository;
import org.springframework.stereotype.Service;
import org.yaml.snakeyaml.Yaml;

import java.io.InputStream;
import java.util.Map;

@Service
public class ReportRegistry {

    private final ReportConfigRepository repo;
    private final Yaml yaml = new Yaml();
    private final TemplateLoader templateLoader;

    public ReportRegistry(ReportConfigRepository repo, TemplateLoader templateLoader) {
        this.repo = repo;
        this.templateLoader = templateLoader;
    }

    public LoadedReport load(String code, String version) {
        ReportConfigEntity e = repo.findFirstByReportCodeAndVersionOrderByIdDesc(code, version)
                .orElseThrow(() -> new IllegalArgumentException("Report not found: " + code + ":" + version));

        Map<String,Object> map = yaml.load(e.getYamlConfig());
        ReportDefinition def = YamlMapper.mapToReportDefinition(map);

        InputStream tpl = null;
        String tplPath = def.template() != null ? def.template().path() : null;
        if (tplPath != null) {
            tpl = templateLoader.open(tplPath);
        }
        return new LoadedReport(def, tpl);
    }

    public record LoadedReport(ReportDefinition def, java.io.InputStream templateStream) {}
}
