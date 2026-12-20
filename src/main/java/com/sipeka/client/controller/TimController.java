package com.sipeka.client.controller;

import com.sipeka.client.model.CabangGame;
import com.sipeka.client.model.Tim;
import com.sipeka.client.service.CrudService;
import com.sipeka.client.service.SampleData;
import com.sipeka.client.util.UiTheme;
import com.sipeka.client.util.ValidationException;
import com.sipeka.client.view.component.SimpleDocumentListener;
import com.sipeka.client.view.master.TimTab;

import javax.swing.RowFilter;
import javax.swing.table.TableModel;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Controller MVC untuk sub-modul Data Tim (/api/tim):
 * menangani pendaftaran tim baru (status awal BELUM_LUNAS), perubahan/penghapusan data tim,
 * pemuatan daftar Cabang Game (/api/cabang-game), serta filter per cabang & pencarian.
 */
public final class TimController extends AbstractCrudController<Tim, TimTab> {
    private static final String ENDPOINT = "/tim";
    private static final String CABANG_ENDPOINT = "/cabang-game";
    private static final Pattern PHONE_PATTERN = Pattern.compile("^(\\+62|0)[0-9]{8,13}$");

    private final CrudService<CabangGame> cabangService;

    public TimController(TimTab view) {
        this(view, new CrudService<>(ENDPOINT, Tim.class), new CrudService<>(CABANG_ENDPOINT, CabangGame.class));
    }

    public TimController(TimTab view, CrudService<Tim> timService, CrudService<CabangGame> cabangService) {
        super(view, timService);
        this.cabangService = Objects.requireNonNull(cabangService, "cabangService");
        setupEventHandlers();
        loadInitialData();
    }

    @Override
    protected void setupEventHandlers() {
        super.setupEventHandlers();
        TimTab view = getView();
        view.getCmbFilterCabang().addActionListener(e -> applyFilters());
        view.getTxtCari().getDocument().addDocumentListener((SimpleDocumentListener) e -> applyFilters());
    }

    @Override
    protected void loadInitialData() {
        super.loadInitialData();
        refreshCabang();
    }

    // ===== Method bisnis =====

    /** Memuat ulang daftar cabang game untuk combo form & filter secara asynchronous. */
    public void refreshCabang() {
        loadLookup(cabangService::findAll, SampleData::cabangGames, getView()::setCabangOptions);
    }

    @Override
    protected Tim validateAndBuildModel() throws ValidationException {
        TimTab view = getView();
        CabangGame cabang = requireSelection(view.getSelectedCabang(), view.getCmbCabang(), "Cabang Game");
        String namaTim = requireText(view.getNamaTimInput(), view.getTxtNamaTim(), "Nama Tim");
        String tag = requireText(view.getTagInput(), view.getTxtTag(), "Tag").toUpperCase(Locale.ROOT);
        String kapten = requireText(view.getKaptenInput(), view.getTxtKapten(), "Kapten");
        String kontak = requireText(view.getKontakInput(), view.getTxtKontak(), "Kontak");
        if (!PHONE_PATTERN.matcher(kontak).matches()) {
            view.getTxtKontak().requestFocusInWindow();
            throw new ValidationException("Kontak harus nomor HP valid (08xx / +62xx, 10-15 digit).");
        }

        Tim tim = new Tim();
        tim.setIdCabang(cabang.getId());
        tim.setNamaCabang(cabang.getSingkatan());
        tim.setNamaTim(namaTim);
        tim.setTag(tag);
        tim.setNamaKapten(kapten);
        tim.setKontak(kontak);

        // Status bayar & kelayakan tanding dikelola oleh modul Validasi Pembayaran
        Tim selected = getSelectedItem();
        tim.setStatusBayar(selected != null && selected.getStatusBayar() != null
                ? selected.getStatusBayar()
                : Tim.STATUS_BELUM_LUNAS);
        tim.setActive(selected != null && selected.getActive() != null
                ? selected.getActive()
                : Boolean.FALSE);
        return tim;
    }

    @Override
    protected List<Tim> createSampleData() {
        return SampleData.tims();
    }

    @Override
    protected void onDataLoaded() {
        CabangGame filter = getView().getSelectedFilterCabang();
        if ((filter != null && filter.getId() != 0) || !getView().getSearchKeyword().isEmpty()) {
            applyFilters();
        }
    }

    private void applyFilters() {
        TimTab view = getView();
        CabangGame filter = view.getSelectedFilterCabang();
        int idCabang = filter != null ? filter.getId() : 0;
        String keyword = view.getSearchKeyword().toLowerCase(Locale.ROOT);
        List<Tim> items = getDisplayedItems();

        view.applyRowFilter(new RowFilter<>() {
            @Override
            public boolean include(Entry<? extends TableModel, ? extends Integer> entry) {
                int index = entry.getIdentifier();
                if (index < 0 || index >= items.size()) {
                    return false;
                }
                Tim tim = items.get(index);
                boolean cabangMatch = idCabang == 0 || tim.getIdCabang() == idCabang;
                boolean keywordMatch = keyword.isEmpty()
                        || contains(tim.getNamaTim(), keyword)
                        || contains(tim.getTag(), keyword)
                        || contains(tim.getNamaKapten(), keyword);
                return cabangMatch && keywordMatch;
            }
        });
        view.showStatus("Menampilkan " + view.getVisibleRowCount() + " dari " + items.size() + " tim.",
                UiTheme.TEXT_MUTED);
    }

    private static boolean contains(String value, String keyword) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(keyword);
    }
}
