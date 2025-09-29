package com.example.reporting.store;

import jakarta.persistence.*;

@Entity
@Table(name = "report_config")
public class ReportConfigEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String reportCode;

    @Column(nullable = false)
    private String version;

    @Lob
    @Column(nullable = false)
    private String yamlConfig;

    @Lob
    private byte[] templateBytes; // not used in this project, but kept for compatibility

    public ReportConfigEntity() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getReportCode() { return reportCode; }
    public void setReportCode(String reportCode) { this.reportCode = reportCode; }

    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version; }

    public String getYamlConfig() { return yamlConfig; }
    public void setYamlConfig(String yamlConfig) { this.yamlConfig = yamlConfig; }

    public byte[] getTemplateBytes() { return templateBytes; }
    public void setTemplateBytes(byte[] templateBytes) { this.templateBytes = templateBytes; }
}
