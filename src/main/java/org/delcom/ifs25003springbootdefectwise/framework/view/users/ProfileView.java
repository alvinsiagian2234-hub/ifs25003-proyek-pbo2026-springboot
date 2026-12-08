package org.delcom.ifs25003springbootdefectwise.framework.view.users;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.streams.DownloadHandler;
import com.vaadin.flow.server.streams.DownloadResponse;
import com.vaadin.flow.server.streams.UploadHandler;
import org.delcom.ifs25003springbootdefectwise.domain.entity.User;
import org.delcom.ifs25003springbootdefectwise.domain.exception.DomainException;
import org.delcom.ifs25003springbootdefectwise.framework.auth.AuthSession;
import org.delcom.ifs25003springbootdefectwise.framework.auth.RouteAccessGuard;
import org.delcom.ifs25003springbootdefectwise.framework.view.MainLayout;
import org.delcom.ifs25003springbootdefectwise.framework.view.components.UiHelper;
import org.delcom.ifs25003springbootdefectwise.usecase.auth.AuthUseCase;

import java.io.ByteArrayInputStream;

@Route(value = "profile", layout = MainLayout.class)
@PageTitle("Profil Saya — DefectWise")
public class ProfileView extends VerticalLayout implements BeforeEnterObserver {

    private final AuthSession authSession;
    private final AuthUseCase authUseCase;

    private byte[] newPhotoBytes;
    private String newPhotoName;
    private String newPhotoType;

    public ProfileView(AuthSession authSession, AuthUseCase authUseCase) {
        this.authSession = authSession;
        this.authUseCase = authUseCase;
        addClassName("dw-page");
        setPadding(false);
        setSpacing(true);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (!RouteAccessGuard.enforceAuthenticated(authSession, event)) {
            return;
        }
        render();
    }

    private void render() {
        removeAll();
        User actor = authSession.requireCurrentUser();
        add(UiHelper.pageHeader("Profil Pengguna", "Kelola nama tampilan, foto profil, dan kata sandi akun Anda."));

        Div profilePanel = new Div();
        profilePanel.addClassName("dw-panel");
        H3 pTitle = new H3("Informasi Akun");
        pTitle.getStyle().set("margin", "0 0 0.75rem").set("font-size", "1.02rem");

        TextField username = new TextField("Username");
        username.setValue(actor.username());
        username.setReadOnly(true);
        username.setWidthFull();

        TextField roleField = new TextField("Peran (Role)");
        roleField.setValue(actor.role().name());
        roleField.setReadOnly(true);
        roleField.setWidthFull();

        TextField fullName = new TextField("Nama Lengkap");
        fullName.setValue(actor.fullName());
        fullName.setWidthFull();

        Div photoPreview = new Div();
        byte[] currentPhoto = authUseCase.loadProfilePhoto(actor);
        if (currentPhoto.length > 0) {
            DownloadHandler dh = DownloadHandler.fromInputStream(e ->
                    new DownloadResponse(new ByteArrayInputStream(currentPhoto), "avatar.png", "image/png", currentPhoto.length));
            Image avatar = new Image(dh, "Foto profil");
            avatar.getStyle().set("width", "72px").set("height", "72px").set("border-radius", "50%").set("object-fit", "cover");
            photoPreview.add(avatar);
        }

        Span uploadNote = new Span("Unggah foto baru (opsional, JPEG/PNG/WebP):");
        uploadNote.getStyle().set("font-size", "0.84rem").set("color", "var(--dw-text-secondary)");
        Upload upload = new Upload();
        upload.setAcceptedFileTypes("image/jpeg", "image/png", "image/webp");
        upload.setMaxFiles(1);
        upload.setUploadHandler(UploadHandler.inMemory((meta, bytes) -> {
            newPhotoBytes = bytes;
            newPhotoName = meta.fileName();
            newPhotoType = meta.contentType();
            uploadNote.setText("Foto siap disimpan: " + newPhotoName);
        }));

        Button saveProfileBtn = new Button("Simpan Profil", e -> {
            try {
                User updated = authUseCase.updateProfile(actor, fullName.getValue(), newPhotoBytes, newPhotoName, newPhotoType);
                authSession.setCurrentUser(updated);
                newPhotoBytes = null;
                UiHelper.notifySuccess("Profil berhasil diperbarui.");
                render();
            } catch (DomainException ex) {
                UiHelper.notifyError(ex.getMessage());
            }
        });
        saveProfileBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        VerticalLayout pBody = new VerticalLayout(pTitle, photoPreview, username, roleField, fullName, uploadNote, upload, saveProfileBtn);
        pBody.setPadding(false);
        profilePanel.add(pBody);

        // Password panel
        Div pwPanel = new Div();
        pwPanel.addClassName("dw-panel");
        H3 pwTitle = new H3("Ubah Kata Sandi");
        pwTitle.getStyle().set("margin", "0 0 0.75rem").set("font-size", "1.02rem");

        PasswordField currentPw = new PasswordField("Password Saat Ini");
        currentPw.setWidthFull();
        PasswordField newPw = new PasswordField("Password Baru (minimal 8 karakter)");
        newPw.setWidthFull();
        Button savePwBtn = new Button("Perbarui Password", e -> {
            try {
                User updated = authUseCase.changePassword(actor, currentPw.getValue(), newPw.getValue());
                authSession.setCurrentUser(updated);
                currentPw.clear();
                newPw.clear();
                UiHelper.notifySuccess("Password berhasil diperbarui.");
            } catch (DomainException ex) {
                UiHelper.notifyError(ex.getMessage());
            }
        });
        savePwBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        VerticalLayout pwBody = new VerticalLayout(pwTitle, currentPw, newPw, savePwBtn);
        pwBody.setPadding(false);
        pwPanel.add(pwBody);

        Div twoCol = new Div(profilePanel, pwPanel);
        twoCol.addClassName("dw-two-col");
        add(twoCol);
    }
}
