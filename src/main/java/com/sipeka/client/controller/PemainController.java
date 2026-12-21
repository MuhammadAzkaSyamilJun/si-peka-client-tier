package com.sipeka.client.controller;

import com.sipeka.client.model.Pemain;
import com.sipeka.client.model.PengaturanTurnamen;
import com.sipeka.client.model.Tim;
import com.sipeka.client.service.CrudService;
import com.sipeka.client.service.SampleData;
import com.sipeka.client.util.UiTheme;
import com.sipeka.client.util.ValidationException;
import com.sipeka.client.view.component.SimpleDocumentListener;
import com.sipeka.client.view.master.PemainTab;

import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.RowFilter;
import javax.swing.SwingWorker;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.TableModel;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutionException;

/**
 * Controller MVC untuk sub-modul Data Pemain / Roster (/api/pemain):
 * menangani CRUD pemain inti & cadangan, pemuatan daftar Tim (/api/tim),
 * serta filter roster per tim & pencarian.
 */
public final class PemainController extends AbstractCrudController<Pemain, PemainTab> {
    private static final String ENDPOINT = "/pemain";
    private static final String TIM_ENDPOINT = "/tim";
    private static final String PENGATURAN_ENDPOINT = "/pengaturan";

    private final CrudService<Tim> timService;
    private final CrudService<PengaturanTurnamen> pengaturanService;
    private final Map<Integer, Integer> timToCabangMap = new HashMap<>();

    public PemainController(PemainTab view) {
        this(view,
                new CrudService<>(ENDPOINT, Pemain.class),
                new CrudService<>(TIM_ENDPOINT, Tim.class),
                new CrudService<>(PENGATURAN_ENDPOINT, PengaturanTurnamen.class));
    }

    public PemainController(PemainTab view, CrudService<Pemain> pemainService, CrudService<Tim> timService) {
        this(view, pemainService, timService, new CrudService<>(PENGATURAN_ENDPOINT, PengaturanTurnamen.class));
    }

    public PemainController(PemainTab view, CrudService<Pemain> pemainService,
                            CrudService<Tim> timService,
                            CrudService<PengaturanTurnamen> pengaturanService) {
        super(view, pemainService);
        this.timService = Objects.requireNonNull(timService, "timService");
        this.pengaturanService = Objects.requireNonNull(pengaturanService, "pengaturanService");
        setupEventHandlers();
        loadInitialData();
    }

    @Override
    protected void setupEventHandlers() {
        super.setupEventHandlers();
        PemainTab view = getView();
        view.getCmbFilterTurnamen().addActionListener(e -> applyFilters());
        view.getTxtCari().getDocument().addDocumentListener((SimpleDocumentListener) e -> applyFilters());
        view.getBtnExportCsv().addActionListener(e -> exportCsv());
    }

    @Override
    protected void loadInitialData() {
        super.loadInitialData();
        refreshTim();
        refreshTurnamen();
    }

    // ===== Method bisnis =====

    /** Memuat ulang daftar tim untuk combo form secara asynchronous. */
    public void refreshTim() {
        loadLookup(timService::findAll, SampleData::tims, timList -> {
            timToCabangMap.clear();
            for (Tim tim : timList) {
                timToCabangMap.put(tim.getId(), tim.getIdCabang());
            }
            getView().setTimOptions(timList);
            applyFilters();
        });
    }

    /** Memuat ulang daftar turnamen/kompetisi secara read-only untuk filter tabel. */
    public void refreshTurnamen() {
        loadLookup(pengaturanService::findAll, PemainController::sampleTurnamen, getView()::setTurnamenOptions);
    }

    private static List<PengaturanTurnamen> sampleTurnamen() {
        return List.of(
                new PengaturanTurnamen(1, 1, "MLBB", "Polindra Esports League S1 (MLBB)", 1, 0, 0, 3, 5, 4, "127.0.0.1", 3000),
                new PengaturanTurnamen(2, 2, "VAL", "Polindra Valorant Cup 2026", 3, 1, 0, 1, 3, 4, "127.0.0.1", 3000)
        );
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
        PengaturanTurnamen filter = getView().getSelectedFilterTurnamen();
        if ((filter != null && filter.getId() != 0) || !getView().getSearchKeyword().isEmpty()) {
            applyFilters();
        }
    }

    private void applyFilters() {
        PemainTab view = getView();
        PengaturanTurnamen filter = view.getSelectedFilterTurnamen();
        int targetGameId = (filter != null && filter.getId() != 0) ? filter.getIdGame() : 0;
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
                boolean turnamenMatch = targetGameId == 0
                        || Integer.valueOf(targetGameId).equals(timToCabangMap.get(pemain.getIdTim()));
                boolean keywordMatch = keyword.isEmpty()
                        || contains(pemain.getNickname(), keyword)
                        || contains(pemain.getNamaLengkap(), keyword)
                        || contains(pemain.getRoleIngame(), keyword);
                return turnamenMatch && keywordMatch;
            }
        });
        long inti = items.stream()
                .filter(p -> targetGameId == 0
                        || Integer.valueOf(targetGameId).equals(timToCabangMap.get(p.getIdTim())))
                .filter(p -> Pemain.STATUS_INTI.equalsIgnoreCase(p.getStatusPemain()))
                .count();
        view.showStatus("Menampilkan " + view.getVisibleRowCount() + " pemain • " + inti + " pemain inti"
                + (targetGameId == 0 ? " (semua turnamen)." : " pada turnamen terpilih."), UiTheme.TEXT_MUTED);
    }

    private static boolean contains(String value, String keyword) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(keyword);
    }

    private void exportCsv() {
        List<Pemain> snapshot = new ArrayList<>(getDisplayedItems());
        if (snapshot.isEmpty()) {
            getView().showWarningDialog("Export CSV", "Tidak ada data pemain untuk diekspor.");
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Simpan Laporan Roster Pemain (CSV)");
        chooser.setFileFilter(new FileNameExtensionFilter("CSV Files (*.csv)", "csv"));
        chooser.setSelectedFile(new File("laporan-pemain.csv"));
        if (chooser.showSaveDialog(getView()) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File selected = chooser.getSelectedFile();
        Path targetPath = selected.getName().toLowerCase(Locale.ROOT).endsWith(".csv")
                ? selected.toPath()
                : Path.of(selected.getAbsolutePath() + ".csv");

        getView().setBusy(true, "Mengekspor data pemain ke CSV...");
        new SwingWorker<Integer, Void>() {
            @Override
            protected Integer doInBackground() throws IOException {
                try (BufferedWriter writer = Files.newBufferedWriter(targetPath, StandardCharsets.UTF_8)) {
                    writer.write("\uFEFFsep=,");
                    writer.newLine();
                    writer.write("ID,Tim,Nickname,Nama Lengkap,Role In-Game,Status Roster");
                    writer.newLine();
                    for (Pemain pemain : snapshot) {
                        writer.write(String.join(",",
                                csvCell(String.valueOf(pemain.getId())),
                                csvCell(pemain.getNamaTim()),
                                csvCell(pemain.getNickname()),
                                csvCell(pemain.getNamaLengkap()),
                                csvCell(pemain.getRoleIngame()),
                                csvCell(pemain.getStatusPemain())));
                        writer.newLine();
                    }
                }
                return snapshot.size();
            }

            @Override
            protected void done() {
                getView().setBusy(false, null);
                try {
                    int count = get();
                    getView().showStatus("Berhasil mengekspor " + count + " pemain ke " + targetPath.getFileName(),
                            UiTheme.SUCCESS);
                    JOptionPane.showMessageDialog(getView(),
                            "Berhasil mengekspor " + count + " data pemain ke:\n" + targetPath,
                            "Export CSV Berhasil", JOptionPane.INFORMATION_MESSAGE);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    handleError(e);
                } catch (ExecutionException e) {
                    handleError(e.getCause() instanceof Exception cause ? cause : e);
                }
            }
        }.execute();
    }

    private static String csvCell(String value) {
        String safe = value == null ? "" : value;
        if (safe.contains(",") || safe.contains("\"") || safe.contains("\n") || safe.contains("\r")) {
            return "\"" + safe.replace("\"", "\"\"") + "\"";
        }
        return safe;
    }
}
