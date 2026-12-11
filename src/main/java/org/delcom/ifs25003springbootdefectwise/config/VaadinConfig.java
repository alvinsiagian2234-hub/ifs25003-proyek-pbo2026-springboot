package org.delcom.ifs25003springbootdefectwise.config;

import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.component.page.Inline;
import com.vaadin.flow.server.AppShellSettings;
import com.vaadin.flow.theme.lumo.Lumo;

@StyleSheet(Lumo.STYLESHEET)
@StyleSheet("styles/defectwise.css")
public class VaadinConfig implements AppShellConfigurator {
    @Override
    public void configurePage(AppShellSettings settings) {
        settings.setPageTitle("DefectWise — Sistem Pengendalian Mutu Konveksi");
        settings.addMetaTag("description",
                "DefectWise adalah sistem pengendalian mutu (QC) produksi konveksi: inspeksi, analisis cacat, corrective action, dan laporan mutu.");
        settings.addLink("icon", "data:,");
        settings.addInlineWithContents("""
                (() => {
                  document.documentElement.lang = 'id';
                  const selector = 'vaadin-connection-indicator';
                  const mark = (indicator) => {
                    if (indicator.getAttribute('role') !== 'region') {
                      indicator.setAttribute('role', 'region');
                      indicator.setAttribute('aria-label', 'Status koneksi');
                    }
                  };
                  const markTree = (node) => {
                    if (!(node instanceof Element)) return;
                    if (node.matches(selector)) mark(node);
                    node.querySelectorAll(selector).forEach(mark);
                  };
                  const observer = new MutationObserver((mutations) => {
                    mutations.forEach((mutation) => mutation.addedNodes.forEach(markTree));
                  });
                  observer.observe(document.documentElement, { childList: true, subtree: true });
                  document.querySelectorAll(selector).forEach(mark);
                })();
                """, Inline.Wrapping.JAVASCRIPT);
    }
}