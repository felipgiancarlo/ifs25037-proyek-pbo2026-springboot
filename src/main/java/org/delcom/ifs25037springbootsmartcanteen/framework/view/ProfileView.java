package org.delcom.ifs25037springbootsmartcanteen.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.avatar.Avatar;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.streams.UploadHandler;
import org.delcom.ifs25037springbootsmartcanteen.adapter.storage.FileStorage;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.User;
import org.delcom.ifs25037springbootsmartcanteen.domain.exception.DomainException;
import org.delcom.ifs25037springbootsmartcanteen.domain.repository.IUserRepository;
import org.delcom.ifs25037springbootsmartcanteen.framework.auth.AuthSession;
import org.delcom.ifs25037springbootsmartcanteen.usecase.UserUseCase;

import java.util.Optional;

@Route(value = "profile", layout = MainLayout.class)
@PageTitle("Profil Saya | SmartCanteen")
public class ProfileView extends VerticalLayout implements BeforeEnterObserver {
    private final IUserRepository userRepository;
    private final UserUseCase userUseCase;
    private final FileStorage fileStorage;

    private User currentUser;
    private final Avatar avatar = new Avatar();
    private final TextField usernameField = new TextField("Username");
    private final TextField roleField = new TextField("Peran");
    private final TextField nameField = new TextField("Nama Lengkap / Nama Stan");
    private final PasswordField newPasswordField = new PasswordField("Password Baru (opsional)");
    private final ProgressBar progressBar = new ProgressBar();

    public ProfileView(
            IUserRepository userRepository,
            UserUseCase userUseCase,
            FileStorage fileStorage
    ) {
        this.userRepository = userRepository;
        this.userUseCase = userUseCase;
        this.fileStorage = fileStorage;

        setSizeFull();
        setPadding(true);
        setSpacing(true);
        getStyle().set("max-width", "1440px").set("margin", "0 auto");

        avatar.setWidth("72px");
        avatar.setHeight("72px");
        avatar.getStyle().set("cursor", "pointer");
        avatar.getElement().addEventListener("click", e -> {
            if (currentUser != null && currentUser.getPhotoPath() != null && !currentUser.getPhotoPath().isBlank()) {
                new ImagePreviewDialog("Foto Profil: " + currentUser.getName(), currentUser.getPhotoPath()).open();
            }
        });

        usernameField.setReadOnly(true);
        usernameField.setWidthFull();
        roleField.setReadOnly(true);
        roleField.setWidthFull();
        nameField.setWidthFull();
        newPasswordField.setWidthFull();
        newPasswordField.setPlaceholder("Minimal 8 karakter (kosongkan jika tidak diganti)");

        progressBar.setIndeterminate(true);
        progressBar.setVisible(false);

        Span photoHint = new Span("Unggah foto profil / logo stan kantin (.jpg / .png):");
        photoHint.getStyle().set("font-size", "0.875rem").set("color", "#4B5563");

        Upload upload = new Upload(UploadHandler.inMemory((metadata, data) -> {
            UI ui = getUI().orElse(null);
            try {
                String oldPhotoPath = currentUser.getPhotoPath();
                String savedPath = fileStorage.save("profiles", metadata.fileName(), data);
                User updated = userUseCase.updatePhoto(currentUser.getId(), savedPath);
                currentUser = updated;
                fileStorage.deleteIfExists(oldPhotoPath);
                if (ui != null) {
                    ui.access(() -> {
                        avatar.setImage(savedPath);
                        Notification.show("Foto profil berhasil diperbarui", 2500, Notification.Position.TOP_END)
                                .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
                    });
                }
            } catch (DomainException ex) {
                if (ui != null) {
                    ui.access(() -> Notification.show(ex.getMessage(), 3500, Notification.Position.TOP_END)
                            .addThemeVariants(NotificationVariant.LUMO_ERROR));
                }
            }
        }));
        upload.setAcceptedFileTypes("image/png", "image/jpeg", "image/webp");
        upload.setMaxFiles(1);
        upload.setMaxFileSize(5 * 1024 * 1024);

        Button saveBtn = new Button("Simpan Profil", e -> saveProfile());
        saveBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        HorizontalLayout identityRow = new HorizontalLayout(avatar, usernameField, roleField);
        identityRow.setWidthFull();
        identityRow.setAlignItems(FlexComponent.Alignment.END);

        VerticalLayout card = PageCard.create(
                "Pengaturan Profil Pengguna",
                "Kelola informasi nama stan, password, dan foto profil.",
                identityRow,
                nameField,
                newPasswordField,
                photoHint,
                upload,
                progressBar,
                saveBtn
        );
        card.setMaxWidth("680px");
        add(card);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        Optional<User> userOpt = AuthSession.currentUser(userRepository);
        if (userOpt.isEmpty()) {
            event.forwardTo("login");
            return;
        }
        this.currentUser = userOpt.get();
        avatar.setName(currentUser.getName());
        if (currentUser.getPhotoPath() != null && !currentUser.getPhotoPath().isBlank()) {
            avatar.setImage(currentUser.getPhotoPath());
        }
        usernameField.setValue(currentUser.getUsername());
        roleField.setValue(currentUser.getRole().label());
        nameField.setValue(currentUser.getName());
        newPasswordField.clear();
    }

    private void saveProfile() {
        progressBar.setVisible(true);
        try {
            User updated = userUseCase.updateProfile(
                    currentUser.getId(),
                    nameField.getValue(),
                    newPasswordField.getValue()
            );
            this.currentUser = updated;
            newPasswordField.clear();
            Notification.show("Profil berhasil diperbarui", 2500, Notification.Position.TOP_END)
                    .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
        } catch (DomainException ex) {
            Notification.show(ex.getMessage(), 3500, Notification.Position.TOP_END)
                    .addThemeVariants(NotificationVariant.LUMO_ERROR);
        } finally {
            progressBar.setVisible(false);
        }
    }
}
