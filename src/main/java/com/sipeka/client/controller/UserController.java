package com.sipeka.client.controller;

import com.sipeka.client.api.ApiException;
import com.sipeka.client.model.Role;
import com.sipeka.client.model.User;
import com.sipeka.client.service.CrudService;
import com.sipeka.client.service.SampleData;
import com.sipeka.client.util.ErrorHandler;
import com.sipeka.client.util.UiTheme;
import com.sipeka.client.util.ValidationException;
import com.sipeka.client.view.component.SimpleDocumentListener;
import com.sipeka.client.view.user.UserTab;

import javax.swing.SwingWorker;
import javax.swing.Timer;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;

/**
 * Controller MVC untuk sub-modul Data User (/api/user):
 * menangani CRUD, aktivasi/nonaktivasi akun, pemuatan daftar Role (/api/role),
 * serta pencarian user asynchronous menggunakan {@link SwingWorker}.
 */
public final class UserController extends AbstractCrudController<User, UserTab> {
    private static final Logger LOGGER = Logger.getLogger(UserController.class.getName());

    private static final String ENDPOINT = "/user";
    private static final String ROLE_ENDPOINT = "/role";
    private static final int SEARCH_DELAY_MS = 350;
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final CrudService<Role> roleService;
    private final Timer searchTimer = new Timer(SEARCH_DELAY_MS, null);
    private UserSearchWorker searchWorker;

    public UserController(UserTab view) {
        this(view, new CrudService<>(ENDPOINT, User.class), new CrudService<>(ROLE_ENDPOINT, Role.class));
    }

    public UserController(UserTab view, CrudService<User> userService, CrudService<Role> roleService) {
        super(view, userService);
        this.roleService = Objects.requireNonNull(roleService, "roleService");
        this.searchTimer.setRepeats(false);
        setupEventHandlers();
        loadInitialData();
    }

    @Override
    protected void setupEventHandlers() {
        super.setupEventHandlers();
        UserTab view = getView();
        searchTimer.addActionListener(e -> searchUsers(view.getSearchKeyword()));
        view.getTxtCari().getDocument().addDocumentListener((SimpleDocumentListener) e -> searchTimer.restart());
        view.getBtnToggleActive().addActionListener(e -> toggleSelectedUserActive());
    }

    @Override
    protected void loadInitialData() {
        super.loadInitialData();
        refreshRoles();
    }

    // ===== Method bisnis =====

    /** Memuat ulang daftar role ke JComboBox secara asynchronous. */
    public void refreshRoles() {
        loadLookup(roleService::findAll, SampleData::roles, getView()::setRoleOptions);
    }

    @Override
    protected User validateAndBuildModel() throws ValidationException {
        UserTab view = getView();
        User user = new User();
        user.setUsername(requireText(view.getUsernameInput(), view.getTxtUsername(), "Username"));
        user.setNamaLengkap(requireText(view.getNamaLengkapInput(), view.getTxtNamaLengkap(), "Nama Lengkap"));

        String email = view.getEmailInput() == null ? "" : view.getEmailInput().trim();
        if (!email.isEmpty() && !EMAIL_PATTERN.matcher(email).matches()) {
            view.getTxtEmail().requestFocusInWindow();
            throw new ValidationException("Format email tidak valid.");
        }
        user.setEmail(email.isEmpty() ? null : email);

        Role role = requireSelection(view.getSelectedRole(), view.getCmbRole(), "Role");
        user.setIdRole(role.getId());
        user.setNamaRole(role.getNamaRole());
        user.setAksesKas(role.isAksesKas());
        user.setActive(view.isActiveSelected());
        user.setPassword(validatePassword(getSelectedItem() == null));
        return user;
    }

    /** Password wajib untuk akun baru; saat ubah data boleh dikosongkan jika tidak diganti. */
    private String validatePassword(boolean required) throws ValidationException {
        UserTab view = getView();
        char[] password = view.getPasswordInput();
        try {
            if (password.length == 0) {
                if (required) {
                    view.getTxtPassword().requestFocusInWindow();
                    throw new ValidationException("Password wajib diisi untuk akun baru.");
                }
                return null;
            }
            if (password.length < UserTab.MIN_PASSWORD_LENGTH) {
                view.getTxtPassword().requestFocusInWindow();
                throw new ValidationException("Password minimal " + UserTab.MIN_PASSWORD_LENGTH + " karakter.");
            }
            return new String(password);
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    @Override
    protected List<User> createSampleData() {
        return SampleData.users();
    }

    @Override
    protected void onSelectionChanged(User user) {
        getView().setToggleButtonState(user != null, user == null || user.isActiveAccount());
    }

    @Override
    protected void onDataLoaded() {
        if (!getView().getSearchKeyword().isBlank()) {
            searchTimer.restart();
        }
    }

    private void toggleSelectedUserActive() {
        User selected = getSelectedItem();
        if (selected == null) {
            return;
        }
        boolean activate = !selected.isActiveAccount();
        User updated = new User(selected);
        updated.setActive(activate);
        submitUpdate(updated, activate ? "Akun berhasil diaktifkan kembali." : "Akun berhasil dinonaktifkan.");
    }

    private void searchUsers(String keyword) {
        if (searchWorker != null && !searchWorker.isDone()) {
            searchWorker.cancel(true);
        }
        UserTab view = getView();
        if (keyword.isEmpty()) {
            replaceDisplayedItems(getCache());
            view.showStatus("Menampilkan seluruh user.", UiTheme.TEXT_MUTED);
            return;
        }
        clearDisplayedItems();
        view.showStatus("Mencari \"" + keyword + "\"...", UiTheme.TEXT_MUTED);
        searchWorker = new UserSearchWorker(keyword, getCache());
        searchWorker.execute();
    }

    /**
     * SwingWorker pencarian user asynchronous:
     * memanggil GET /api/user?q=... di background thread, memfilter kecocokan kata kunci,
     * lalu mengalirkan hasil ke tabel View melalui publish/process di EDT.
     */
    private final class UserSearchWorker extends SwingWorker<List<User>, User> {
        private final String keyword;
        private final List<User> localSnapshot;
        private volatile boolean localSearch;

        UserSearchWorker(String keyword, List<User> localSnapshot) {
            this.keyword = keyword;
            this.localSnapshot = localSnapshot;
        }

        @Override
        protected List<User> doInBackground() throws IOException, ApiException {
            List<User> matches = filterByKeyword(fetchCandidates());
            for (User user : matches) {
                if (isCancelled()) {
                    break;
                }
                publish(user);
            }
            return matches;
        }

        private List<User> fetchCandidates() throws IOException, ApiException {
            if (isSampleMode()) {
                localSearch = true;
                return localSnapshot;
            }
            try {
                return getService().search(keyword);
            } catch (IOException | ApiException e) {
                if (!ErrorHandler.canUseSampleData(e)) {
                    throw e;
                }
                LOGGER.log(Level.INFO, "Server tidak tersedia, pencarian dilakukan lokal: {0}", e.getMessage());
                localSearch = true;
                return localSnapshot;
            }
        }

        private List<User> filterByKeyword(List<User> source) {
            String needle = keyword.toLowerCase(Locale.ROOT);
            List<User> result = new ArrayList<>();
            for (User user : source) {
                if (contains(user.getUsername(), needle)
                        || contains(user.getNamaLengkap(), needle)
                        || contains(user.getNamaRole(), needle)
                        || contains(user.getEmail(), needle)) {
                    result.add(user);
                }
            }
            return result;
        }

        private boolean contains(String value, String needle) {
            return value != null && value.toLowerCase(Locale.ROOT).contains(needle);
        }

        @Override
        protected void process(List<User> chunk) {
            if (!isCancelled()) {
                appendDisplayedItems(chunk);
            }
        }

        @Override
        protected void done() {
            if (isCancelled()) {
                return;
            }
            try {
                List<User> result = get();
                String suffix = localSearch ? " (pencarian lokal — server offline)." : ".";
                getView().showStatus("Ditemukan " + result.size() + " user untuk \"" + keyword + "\"" + suffix,
                        result.isEmpty() ? UiTheme.WARNING : UiTheme.SUCCESS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                handleError(e);
            } catch (ExecutionException e) {
                handleError(e.getCause() instanceof Exception cause ? cause : e);
            }
        }
    }
}
