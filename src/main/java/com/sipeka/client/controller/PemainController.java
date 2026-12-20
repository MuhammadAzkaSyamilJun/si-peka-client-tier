package com.sipeka.client.controller;

import com.sipeka.client.model.Pemain;
import com.sipeka.client.model.Tim;
import com.sipeka.client.service.CrudService;
import com.sipeka.client.service.SampleData;
import com.sipeka.client.util.UiTheme;
import com.sipeka.client.util.ValidationException;
import com.sipeka.client.view.component.SimpleDocumentListener;
import com.sipeka.client.view.master.PemainTab;

import javax.swing.RowFilter;
import javax.swing.table.TableModel;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Controller MVC untuk sub-modul Data Pemain / Roster (/api/pemain):
 * menangani CRUD pemain inti & cadangan, pemuatan daftar Tim (/api/tim),
 * serta filter roster per tim & pencarian.
 */
public final class PemainController extends AbstractCrudController<Pemain, PemainTab> {
    private static final String ENDPOINT = "/pemain";
    private static final String TIM_ENDPOINT = "/tim";

    private final CrudService<Tim> timService;

    public PemainController(PemainTab view) {
        this(view, new CrudService<>(ENDPOINT, Pemain.class), new CrudService<>(TIM_ENDPOINT, Tim.class));
    }

    public PemainController(PemainTab view, CrudService<Pemain> pemainService, CrudService<Tim> timService) {
        super(view, pemainService);
        this.timService = Objects.requireNonNull(timService, "timService");
        setupEventHandlers();
        loadInitialData();
    }

    @Override
    protected void setupEventHandlers() {
        super.setupEventHandlers();
        PemainTab view = getView();
        view.getCmbFilterTim().addActionListener(e -> applyFilters());
        view.getTxtCari().getDocument().addDocumentListener((SimpleDocumentListener) e -> applyFilters());
    }

    @Override
    protected void loadInitialData() {
        super.loadInitialData();
        refreshTim();
    }

    // ===== Method bisnis =====

    /** Memuat ulang daftar tim untuk combo form & filter secara asynchronous. */
    public void refreshTim() {
        loadLookup(timService::findAll, SampleData::tims, getView()::setTimOptions);
    }

    @Override
    protected Pemain validateAndBuildModel() throws ValidationException {
        PemainTab view = getView();
        Tim tim = requireSelection(view.getSelectedTim(), view.getCmbTim(), "Tim");
        String nickname = requireText(view.getNicknameInput(), view.getTxtNickname(), "Nickname");
        String namaLengkap = requireText(view.getNamaLengkapInput(), view.getTxtNamaLengkap(), "Nama Lengkap");
        String roleIngame = requireText(view.getRoleIngameInput(), view.getCmbRoleIngame(), "Role In-Game");
        String status = requireSelection(view.getSelectedStatus(), view.getCmbStatus(), "Status Roster");
        return new Pemain(0, tim.getId(), tim.getNamaTim(), nickname, namaLengkap, roleIngame, status);
    }

    @Override
    protected List<Pemain> createSampleData() {
        return SampleData.pemains();
    }

    @Override
    protected void onDataLoaded() {
        Tim filter = getView().getSelectedFilterTim();
        if ((filter != null && filter.getId() != 0) || !getView().getSearchKeyword().isEmpty()) {
            applyFilters();
        }
    }

    private void applyFilters() {
        PemainTab view = getView();
        Tim filter = view.getSelectedFilterTim();
        int idTim = filter != null ? filter.getId() : 0;
        String keyword = view.getSearchKeyword().toLowerCase(Locale.ROOT);
        List<Pemain> items = getDisplayedItems();

        view.applyRowFilter(new RowFilter<>() {
            @Override
            public boolean include(Entry<? extends TableModel, ? extends Integer> entry) {
                int index = entry.getIdentifier();
                if (index < 0 || index >= items.size()) {
                    return false;
                }
                Pemain pemain = items.get(index);
                boolean timMatch = idTim == 0 || pemain.getIdTim() == idTim;
                boolean keywordMatch = keyword.isEmpty()
                        || contains(pemain.getNickname(), keyword)
                        || contains(pemain.getNamaLengkap(), keyword)
                        || contains(pemain.getRoleIngame(), keyword);
                return timMatch && keywordMatch;
            }
        });
        long inti = items.stream()
                .filter(p -> idTim == 0 || p.getIdTim() == idTim)
                .filter(p -> Pemain.STATUS_INTI.equalsIgnoreCase(p.getStatusPemain()))
                .count();
        view.showStatus("Menampilkan " + view.getVisibleRowCount() + " pemain • " + inti + " pemain inti"
                + (idTim == 0 ? " (semua tim)." : " di tim terpilih."), UiTheme.TEXT_MUTED);
    }

    private static boolean contains(String value, String keyword) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(keyword);
    }
}
