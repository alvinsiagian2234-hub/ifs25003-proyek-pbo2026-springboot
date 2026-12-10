package org.delcom.ifs25003springbootdefectwise.config;

import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.component.page.Inline;
import com.vaadin.flow.component.page.Push;
import com.vaadin.flow.server.AppShellSettings;
import com.vaadin.flow.theme.lumo.Lumo;

@Push
@StyleSheet(Lumo.STYLESHEET)
@StyleSheet("styles/defectwise.css")
public class VaadinConfig implements AppShellConfigurator {
    @Override
    public void configurePage(AppShellSettings settings) {
        settings.setPageTitle("DefectWise — Sistem Pengendalian Mutu Konveksi");
        settings.addMetaTag("description",
                "DefectWise adalah sistem pengendalian mutu (QC) produksi konveksi: inspeksi, analisis cacat, corrective action, dan laporan mutu.");
        settings.addLink("icon", "data:,");
        // Indikator koneksi bawaan Vaadin berada di luar landmark (aturan Axe "region").
        // Dijadikan landmark region bernama agar kontennya dianggap berada di dalam landmark.
        settings.addInlineWithContents(
                "document.addEventListener('DOMContentLoaded',function(){"
                        + "var fix=function(){document.querySelectorAll('vaadin-connection-indicator')"
                        + ".forEach(function(e){"
                        + "if(e.getAttribute('role')!=='region'){"
                        + "e.setAttribute('role','region');"
                        + "e.setAttribute('aria-label','Status koneksi');"
                        + "}});};"
                        + "fix();"
                        + "new MutationObserver(fix).observe(document.body,{childList:true,subtree:true});"
                        + "});",
                Inline.Wrapping.JAVASCRIPT);
    }
}