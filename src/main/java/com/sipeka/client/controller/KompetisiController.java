package com.sipeka.client.controller;

import com.google.gson.reflect.TypeToken;
import com.sipeka.client.api.ApiClient;
import com.sipeka.client.api.ApiException;
import com.sipeka.client.api.RealtimeClient;
import com.sipeka.client.model.FaseKompetisi;
import com.sipeka.client.model.Klasemen;
import com.sipeka.client.model.PengaturanTurnamen;
import com.sipeka.client.model.Pertandingan;
import com.sipeka.client.report.kompetisi.FaseKompetisiReportBuilder;
import com.sipeka.client.report.kompetisi.KlasemenBracketReportBuilder;
import com.sipeka.client.report.kompetisi.PdfReportExporter;
import com.sipeka.client.report.kompetisi.PertandinganReportBuilder;
import com.sipeka.client.report.kompetisi.ReportDocument;
import com.sipeka.client.report.kompetisi.ReportDocumentBuilder;
import com.sipeka.client.report.kompetisi.ReportExporter;
import com.sipeka.client.service.CrudService;
import com.sipeka.client.util.ErrorHandler;
import com.sipeka.client.util.Session;
import com.sipeka.client.util.UiTheme;
import com.sipeka.client.util.ValidationException;
import com.sipeka.client.view.KompetisiPanel;
import com.sipeka.client.view.component.PlayoffsBracketPanel;
import com.sipeka.client.worker.ApiWorker;

import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Controller MVC untuk Modul 3 — Kompetisi:
 * mengelola pemanggilan API (/api/fase, /api/pertandingan, /api/klasemen) via {@link ApiWorker},
 * pemfilteran &amp; pencarian klasemen, pembaruan skor, ekspor laporan PDF, serta fallback data sampel.
 */
public final class KompetisiController {
    private static final Logger LOGGER = Logger.getLogger(KompetisiController.class.getName());
    private static final String FASE_ENDPOINT = "/fase";
    private static final String PERTANDINGAN_ENDPOINT = "/pertandingan";
    private static final String KLASEMEN_ENDPOINT = "/klasemen";
    private static final String PENGATURAN_ENDPOINT = "/pengaturan";
    private static final int MATCH_PAGE_SIZE = 50;
    private static final int REALTIME_DEBOUNCE_MS = 400;
    private static final Type PERTANDINGAN_LIST_TYPE = TypeToken.getParameterized(List.class, Pertandingan.class).getType();
    private static final DateTimeFormatter FILE_DATE_FMT = DateTimeFormatter.BASIC_ISO_DATE;
    private static final Set<String> VALID_STATUS = Set.of(
            Pertandingan.STATUS_TERJADWAL,
            Pertandingan.STATUS_LIVE,
            Pertandingan.STATUS_SELESAI
    );
    private static final BracketSlotSpec SPEC_UB_SF1 = new BracketSlotSpec("UB SF 1", "UB-SF1", "SF1", "UPPER BRACKET SF 1");
    private static final BracketSlotSpec SPEC_UB_SF2 = new BracketSlotSpec("UB SF 2", "UB-SF2", "SF2", "UPPER BRACKET SF 2");
    private static final BracketSlotSpec SPEC_UB_FIN = new BracketSlotSpec("UB FINAL", "UB-FIN", "UBF", "UPPER BRACKET FINAL");
    private static final BracketSlotSpec SPEC_LB_R1 = new BracketSlotSpec("LB R1", "LB-R1", "LBR1", "LOWER BRACKET R1");
    private static final BracketSlotSpec SPEC_LB_FIN = new BracketSlotSpec("LB FINAL", "LB-FIN", "LBF", "LOWER BRACKET FINAL");

    private final KompetisiPanel view;
    private final CrudService<FaseKompetisi> faseService;
    private final CrudService<Pertandingan> pertandinganService;
    private final CrudService<Klasemen> klasemenService;
    private final CrudService<PengaturanTurnamen> pengaturanService;
    private final ReportExporter reportExporter;
    private final PertandinganPageFetcher matchPageFetcher;

    private final ReportDocumentBuilder<FaseKompetisiReportBuilder.Input> faseReportBuilder =
            new FaseKompetisiReportBuilder();
    private final ReportDocumentBuilder<PertandinganReportBuilder.Input> pertandinganReportBuilder =
            new PertandinganReportBuilder();
    private final ReportDocumentBuilder<KlasemenBracketReportBuilder.Input> klasemenReportBuilder =
            new KlasemenBracketReportBuilder();

    private final List<FaseKompetisi> allFaseCache = new ArrayList<>();
    private final List<Pertandingan> allMatchesCache = new ArrayList<>();
    private final List<Pertandingan> displayedMatchesCache = new ArrayList<>();
    private final List<Klasemen> allKlasemenCache = new ArrayList<>();
    private final List<KlasemenBracketReportBuilder.StandingEntry> displayedKlasemenEntries = new ArrayList<>();
    private final List<PengaturanTurnamen> allPengaturanCache = new ArrayList<>();
    private final Timer realtimeDebounceTimer;
    private RealtimeClient realtimeClient;
    private PlayoffsBracketPanel.BracketData currentBracketData;
    private PengaturanTurnamen.FormatTurnamen currentFormatTurnamen = PengaturanTurnamen.FormatTurnamen.LIGA_KNOCKOUT;
    private boolean currentSingleElimination;
    private int currentMatchPage;
    private ApiWorker<MatchPageResult> pertandinganPageWorker;
    private ApiWorker<List<Klasemen>> klasemenSearchWorker;
    private boolean updatingTurnamenOptions;
    private boolean loading;
    private boolean reloadPending;
    private long lastReloadInitiatedMs;
    private boolean sampleMode;

    public KompetisiController(KompetisiPanel view) {
        this(view,
                new CrudService<>(FASE_ENDPOINT, FaseKompetisi.class),
                new CrudService<>(PERTANDINGAN_ENDPOINT, Pertandingan.class),
                new CrudService<>(KLASEMEN_ENDPOINT, Klasemen.class),
                new CrudService<>(PENGATURAN_ENDPOINT, PengaturanTurnamen.class),
                new PdfReportExporter());
    }

    public KompetisiController(KompetisiPanel view,
                               CrudService<FaseKompetisi> faseService,
                               CrudService<Pertandingan> pertandinganService,
                               CrudService<Klasemen> klasemenService) {
        this(view, faseService, pertandinganService, klasemenService,
                new CrudService<>(PENGATURAN_ENDPOINT, PengaturanTurnamen.class),
                new PdfReportExporter());
    }

    public KompetisiController(KompetisiPanel view,
                               CrudService<FaseKompetisi> faseService,
                               CrudService<Pertandingan> pertandinganService,
                               CrudService<Klasemen> klasemenService,
                               CrudService<PengaturanTurnamen> pengaturanService) {
        this(view, faseService, pertandinganService, klasemenService, pengaturanService, new PdfReportExporter());
    }

    public KompetisiController(KompetisiPanel view,
                               CrudService<FaseKompetisi> faseService,
                               CrudService<Pertandingan> pertandinganService,
                               CrudService<Klasemen> klasemenService,
                               CrudService<PengaturanTurnamen> pengaturanService,
                               ReportExporter reportExporter) {
        this(view, faseService, pertandinganService, klasemenService, pengaturanService,
                reportExporter, KompetisiController::fetchPertandinganPageFromServer);
    }

    public KompetisiController(KompetisiPanel view,
                               CrudService<FaseKompetisi> faseService,
                               CrudService<Pertandingan> pertandinganService,
                               CrudService<Klasemen> klasemenService,
                               CrudService<PengaturanTurnamen> pengaturanService,
                               ReportExporter reportExporter,
                               PertandinganPageFetcher matchPageFetcher) {
        this.view = Objects.requireNonNull(view, "view");
        this.faseService = Objects.requireNonNull(faseService, "faseService");
        this.pertandinganService = Objects.requireNonNull(pertandinganService, "pertandinganService");
        this.klasemenService = Objects.requireNonNull(klasemenService, "klasemenService");
        this.pengaturanService = Objects.requireNonNull(pengaturanService, "pengaturanService");
        this.reportExporter = Objects.requireNonNull(reportExporter, "reportExporter");
        this.matchPageFetcher = Objects.requireNonNull(matchPageFetcher, "matchPageFetcher");
        this.realtimeDebounceTimer = new Timer(REALTIME_DEBOUNCE_MS, e -> reload());
        this.realtimeDebounceTimer.setRepeats(false);
        setupEventHandlers();
        loadInitialData();
        startRealtimeListener();
    }

    private void startRealtimeListener() {
        if (Session.isOfflineMode()) {
            return;
        }
        realtimeClient = new RealtimeClient(this::handleRealtimeEvent);
        realtimeClient.start();
    }

    public void stopRealtimeListener() {
        realtimeDebounceTimer.stop();
        if (realtimeClient != null) {
            realtimeClient.stop();
            realtimeClient = null;
        }
    }

    /** Menerima event WebSocket real-time dengan debounce agar tidak memicu spam API. */
    public void handleRealtimeEvent(String event) {
        if (!isRealtimeRelevantEvent(event)) {
            return;
        }
        Runnable schedule = () -> {
            if (System.currentTimeMillis() - lastReloadInitiatedMs < 150 && !loading) {
                return;
            }
            realtimeDebounceTimer.restart();
        };
        if (SwingUtilities.isEventDispatchThread()) {
            schedule.run();
        } else {
            SwingUtilities.invokeLater(schedule);
        }
    }

    private static boolean isRealtimeRelevantEvent(String event) {
        if (event == null || event.isBlank()) {
            return false;
        }
        String lower = event.toLowerCase(Locale.ROOT);
        return lower.contains("pertandingan")
                || lower.contains("fase")
                || lower.contains("klasemen")
                || lower.contains("pengaturan")
                || lower.contains("skor")
                || lower.contains("score")
                || lower.contains("turnamen")
                || lower.contains("bracket")
                || lower.contains("update")
                || lower.contains("refresh")
                || lower.contains("sync")
                || lower.contains("broadcast");
    }

    private void setupEventHandlers() {
        boolean isPeserta = Session.getRole() != null
                && Session.getRole().toLowerCase(Locale.ROOT).contains("peserta");
        view.setUpdateSkorVisible(!isPeserta);

        view.onRefresh(this::reload);
        view.onExportFasePdf(this::handleExportFasePdf);
        view.onExportPertandinganPdf(this::handleExportPertandinganPdf);
        view.onExportKlasemenBracketPdf(this::handleExportKlasemenBracketPdf);
        view.onStatusFilterChanged(() -> {
            currentMatchPage = 0;
            loadPertandinganPage();
        });
        view.onPertandinganSearch(() -> {
            currentMatchPage = 0;
            loadPertandinganPage();
        });
        view.onPertandinganPrevPage(() -> {
            if (currentMatchPage > 0) {
                currentMatchPage--;
                loadPertandinganPage();
            }
        });
        view.onPertandinganNextPage(() -> {
            currentMatchPage++;
            loadPertandinganPage();
        });
        view.onUpdateSkor(this::handleUpdateScore);
        view.onPanelShown(this::reload);

        view.onKlasemenKeywordChanged(this::applyKlasemenFilter);
        view.onKlasemenSearch(this::triggerKlasemenSearch);
        view.onKlasemenReset(this::resetKlasemenSearch);
        view.onTurnamenFilterChanged(() -> {
            if (!updatingTurnamenOptions) {
                applyKlasemenFilter();
            }
        });
    }

    private void loadInitialData() {
        reload();
    }

    /** Memuat ulang data fase, pertandingan, klasemen, dan pengaturan turnamen dari PHP REST API. */
    public void reload() {
        if (loading) {
            reloadPending = true;
            return;
        }
        loading = true;
        lastReloadInitiatedMs = System.currentTimeMillis();
        view.setRefreshEnabled(false);
        view.setStatus("Memuat data kompetisi secara asynchronous (SwingWorker)...", UiTheme.TEXT_MUTED);

        ApiWorker.run(this::fetchAllFromApi,
                snapshot -> {
                    loading = false;
                    sampleMode = false;
                    applySnapshot(snapshot);
                    view.setStatus("● Terhubung ke server (" + faseService.getEndpoint() + ", "
                            + pertandinganService.getEndpoint() + ", " + klasemenService.getEndpoint() + ")", UiTheme.SUCCESS);
                    view.setRefreshEnabled(true);
                    if (reloadPending) {
                        reloadPending = false;
                        reload();
                    }
                },
                error -> {
                    loading = false;
                    view.setRefreshEnabled(true);
                    LOGGER.log(Level.WARNING, "Gagal memuat data kompetisi dari API", error);
                    if (ErrorHandler.canUseSampleData(error)) {
                        sampleMode = true;
                        applySnapshot(sampleSnapshot());
                        view.setStatus("● Server API belum aktif — menampilkan data sampel (mode offline)", UiTheme.WARNING);
                    } else {
                        view.setStatus(ErrorHandler.describe(error), UiTheme.DANGER);
                    }
                    if (reloadPending) {
                        reloadPending = false;
                        reload();
                    }
                });
    }

    private KompetisiSnapshot fetchAllFromApi() throws IOException, ApiException {
        List<FaseKompetisi> faseList = faseService.findAll();
        List<Pertandingan> matchList = pertandinganService.findAll();
        MatchPageResult matchPage = fetchPageResult(
                currentMatchPage, view.getSelectedStatusFilter(), view.getPertandinganSearchKeyword());
        List<Klasemen> klasemenList = klasemenService.findAll();
        List<PengaturanTurnamen> pengaturanList = pengaturanService.findAll();
        return new KompetisiSnapshot(faseList, matchList, matchPage, klasemenList, pengaturanList);
    }

    private void applySnapshot(KompetisiSnapshot snapshot) {
        allPengaturanCache.clear();
        allPengaturanCache.addAll(snapshot.pengaturanList());

        allFaseCache.clear();
        allFaseCache.addAll(snapshot.faseList());
        view.setFaseList(allFaseCache);

        allMatchesCache.clear();
        allMatchesCache.addAll(snapshot.matchList());
        applyMatchPageResult(snapshot.matchPage());
        refreshBracketCards();

        allKlasemenCache.clear();
        allKlasemenCache.addAll(snapshot.klasemenList());
        refreshTurnamenOptions();
        applyKlasemenFilter();
    }

    private void refreshTurnamenOptions() {
        Set<String> names = new LinkedHashSet<>();
        for (PengaturanTurnamen p : allPengaturanCache) {
            if (p.getNamaTurnamen() != null && !p.getNamaTurnamen().isBlank()) {
                names.add(p.getNamaTurnamen());
            }
        }
        for (Klasemen k : allKlasemenCache) {
            if (k.getNamaTurnamen() != null && !k.getNamaTurnamen().isBlank()) {
                names.add(k.getNamaTurnamen());
            }
        }
        for (FaseKompetisi f : allFaseCache) {
            if (f.getNamaTurnamen() != null && !f.getNamaTurnamen().isBlank()) {
                names.add(f.getNamaTurnamen());
            }
        }
        for (Pertandingan m : allMatchesCache) {
            if (m.getNamaTurnamen() != null && !m.getNamaTurnamen().isBlank()) {
                names.add(m.getNamaTurnamen());
            }
        }
        updatingTurnamenOptions = true;
        try {
            view.setTurnamenFilterOptions(new ArrayList<>(names));
        } finally {
            updatingTurnamenOptions = false;
        }
    }

    private void triggerKlasemenSearch() {
        applyKlasemenFilter();
        String keyword = view.getKlasemenSearchKeyword();
        if (sampleMode || keyword.isEmpty()) {
            return;
        }
        if (klasemenSearchWorker != null && !klasemenSearchWorker.isDone()) {
            klasemenSearchWorker.cancel(true);
        }
        klasemenSearchWorker = ApiWorker.run(
                () -> klasemenService.search(keyword),
                serverRows -> {
                    if (!serverRows.isEmpty() && serverRows.size() >= allKlasemenCache.size()) {
                        allKlasemenCache.clear();
                        allKlasemenCache.addAll(serverRows);
                    }
                    applyKlasemenFilterOn(serverRows);
                },
                error -> {
                    LOGGER.log(Level.WARNING, "Pencarian klasemen ke API gagal", error);
                    if (!ErrorHandler.canUseSampleData(error)) {
                        view.setStatus(ErrorHandler.describe(error), UiTheme.DANGER);
                    }
                });
    }

    private void resetKlasemenSearch() {
        if (klasemenSearchWorker != null && !klasemenSearchWorker.isDone()) {
            klasemenSearchWorker.cancel(true);
        }
        updatingTurnamenOptions = true;
        try {
            view.resetKlasemenFilters();
        } finally {
            updatingTurnamenOptions = false;
        }
        applyKlasemenFilter();
    }

    private void applyKlasemenFilter() {
        applyKlasemenFilterOn(allKlasemenCache);
    }

    private void applyKlasemenFilterOn(List<Klasemen> source) {
        String turnamenFilter = view.getSelectedTurnamenFilter();
        String keyword = view.getKlasemenSearchKeyword().toLowerCase(Locale.ROOT);
        boolean filterAllTurnamen = KompetisiPanel.ALL_TOURNAMENTS.equals(turnamenFilter);

        Map<Integer, Integer> trueRankById = computeTrueRanksById();
        Map<Integer, Integer> fallbackRankByFase = new HashMap<>();
        List<KompetisiPanel.KlasemenRow> displayRows = new ArrayList<>();
        displayedKlasemenEntries.clear();

        for (Klasemen k : source) {
            int fallbackRank = fallbackRankByFase.merge(k.getIdFase(), 1, Integer::sum);
            int faseRank = trueRankById.getOrDefault(k.getId(), fallbackRank);
            boolean turnamenMatch = filterAllTurnamen
                    || (k.getNamaTurnamen() != null && k.getNamaTurnamen().equalsIgnoreCase(turnamenFilter));
            boolean keywordMatch = keyword.isEmpty() || matchesKlasemenKeyword(k, keyword);

            if (turnamenMatch && keywordMatch) {
                boolean lolos = k.isLolosPlayoffs(faseRank);
                String keterangan = lolos
                        ? KompetisiPanel.STATUS_LOLOS_PLAYOFFS
                        : KompetisiPanel.STATUS_ZONA_ELIMINASI;
                int main = k.getMain() > 0 ? k.getMain() : (k.getMenang() + k.getKalah());
                int seri = Math.max(0, main - k.getMenang() - k.getKalah());
                displayedKlasemenEntries.add(new KlasemenBracketReportBuilder.StandingEntry(
                        faseRank,
                        k.getNamaTim(),
                        main,
                        k.getMenang(),
                        seri,
                        k.getKalah(),
                        k.getPoin(),
                        k.getNetGameWin(),
                        k.getGameWin(),
                        k.getGameLose(),
                        keterangan,
                        lolos
                ));
                displayRows.add(new KompetisiPanel.KlasemenRow(
                        faseRank,
                        k.getNamaTim(),
                        k.getPoin(),
                        k.getMenang(),
                        k.getKalah(),
                        k.getNetGameWin(),
                        k.getGameWin(),
                        k.getGameLose(),
                        keterangan
                ));
            }
        }

        view.setKlasemenRows(displayRows);
        updateKlasemenSubtitle(turnamenFilter, keyword, displayRows.size());
        refreshBracketCards();
    }

    private Map<Integer, Integer> computeTrueRanksById() {
        Map<Integer, Integer> rankCounterByFase = new HashMap<>();
        Map<Integer, Integer> rankById = new HashMap<>();
        for (Klasemen k : allKlasemenCache) {
            int rank = rankCounterByFase.merge(k.getIdFase(), 1, Integer::sum);
            if (k.getId() > 0) {
                rankById.put(k.getId(), rank);
            }
        }
        return rankById;
    }

    private boolean matchesKlasemenKeyword(Klasemen k, String needle) {
        if (containsIgnoreCase(k.getNamaTim(), needle)
                || containsIgnoreCase(k.getSingkatanTim(), needle)
                || containsIgnoreCase(k.getNamaTurnamen(), needle)
                || containsIgnoreCase(k.getNamaFase(), needle)
                || containsIgnoreCase(k.getLokasi(), needle)) {
            return true;
        }
        for (FaseKompetisi f : allFaseCache) {
            if (f.getId() == k.getIdFase()
                    && (containsIgnoreCase(f.getNamaGame(), needle)
                    || containsIgnoreCase(f.getSingkatanGame(), needle)
                    || containsIgnoreCase(f.getNamaTurnamen(), needle))) {
                return true;
            }
        }
        for (Pertandingan m : allMatchesCache) {
            if (m.getIdFase() == k.getIdFase()
                    && (m.getIdTimA() == k.getIdTim() || m.getIdTimB() == k.getIdTim())
                    && (containsIgnoreCase(m.getBabak(), needle)
                    || containsIgnoreCase(m.getKodeMatch(), needle)
                    || containsIgnoreCase(m.getNamaTurnamen(), needle))) {
                return true;
            }
        }
        return false;
    }

    private void updateKlasemenSubtitle(String turnamenFilter, String keyword, int rowCount) {
        String turnamenLabel = KompetisiPanel.ALL_TOURNAMENTS.equals(turnamenFilter)
                ? "Semua Turnamen"
                : turnamenFilter;
        TournamentDisplayConfig config = resolveTournamentDisplayConfig(turnamenFilter);
        if (config.format() == PengaturanTurnamen.FormatTurnamen.KNOCKOUT_ONLY) {
            String elimText = config.singleElimination() ? "Single Elimination" : "Double Elimination";
            view.setKlasemenSubtitle(turnamenLabel + " • Knockout Saja (" + elimText + ")");
            return;
        }
        String faseInfo = config.format() == PengaturanTurnamen.FormatTurnamen.LIGA_ONLY
                ? "Klasemen / Liga Saja"
                : resolveActiveFaseInfo(turnamenFilter);
        String searchSuffix = keyword.isEmpty() ? "" : " • Pencarian: \"" + view.getKlasemenSearchKeyword() + "\"";
        view.setKlasemenSubtitle(turnamenLabel + " • " + faseInfo + " (" + rowCount + " tim)" + searchSuffix);
    }

    private String resolveActiveFaseInfo(String turnamenFilter) {
        for (FaseKompetisi f : allFaseCache) {
            boolean matchesTurnamen = KompetisiPanel.ALL_TOURNAMENTS.equals(turnamenFilter)
                    || (f.getNamaTurnamen() != null && f.getNamaTurnamen().equalsIgnoreCase(turnamenFilter));
            if (matchesTurnamen && "LIGA".equalsIgnoreCase(f.getTipeFase()) && f.getNamaFase() != null) {
                return f.getNamaFase();
            }
        }
        for (PengaturanTurnamen p : allPengaturanCache) {
            if (!KompetisiPanel.ALL_TOURNAMENTS.equals(turnamenFilter)
                    && p.getNamaTurnamen() != null
                    && p.getNamaTurnamen().equalsIgnoreCase(turnamenFilter)
                    && p.getTopLolosPlayoff() > 0) {
                return "Regular Season Liga • Top " + p.getTopLolosPlayoff() + " Lolos Playoffs";
            }
        }
        return "Regular Season Liga • Top 4 Lolos Playoffs";
    }

    private static boolean containsIgnoreCase(String value, String needle) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(needle);
    }

    private void loadPertandinganPage() {
        String status = view.getSelectedStatusFilter();
        String keyword = view.getPertandinganSearchKeyword();
        int requestedPage = Math.max(0, currentMatchPage);

        if (sampleMode) {
            applyMatchPageResult(buildLocalMatchPage(requestedPage, status, keyword));
            return;
        }

        if (pertandinganPageWorker != null && !pertandinganPageWorker.isDone()) {
            pertandinganPageWorker.cancel(true);
        }
        view.setMatchPaginationEnabled(false);

        pertandinganPageWorker = ApiWorker.run(
                () -> fetchPageResult(requestedPage, status, keyword),
                result -> {
                    view.setMatchPaginationEnabled(true);
                    applyMatchPageResult(result);
                },
                error -> {
                    view.setMatchPaginationEnabled(true);
                    LOGGER.log(Level.WARNING, "Gagal memuat halaman pertandingan", error);
                    if (ErrorHandler.canUseSampleData(error)) {
                        applyMatchPageResult(buildLocalMatchPage(requestedPage, status, keyword));
                        view.setStatus("● Server API tidak terjangkau — menampilkan filter lokal", UiTheme.WARNING);
                    } else {
                        view.setStatus(ErrorHandler.describe(error), UiTheme.DANGER);
                    }
                });
    }

    private MatchPageResult fetchPageResult(int page, String status, String keyword)
            throws IOException, ApiException {
        int safePage = Math.max(0, page);
        int offset = safePage * MATCH_PAGE_SIZE;
        List<Pertandingan> fetched = matchPageFetcher.fetch(MATCH_PAGE_SIZE + 1, offset, status, keyword);
        if (fetched == null) {
            fetched = List.of();
        }
        boolean hasNext = fetched.size() > MATCH_PAGE_SIZE;
        List<Pertandingan> pageRows = hasNext
                ? new ArrayList<>(fetched.subList(0, MATCH_PAGE_SIZE))
                : new ArrayList<>(fetched);
        if (pageRows.isEmpty() && safePage > 0) {
            return fetchPageResult(0, status, keyword);
        }
        return new MatchPageResult(safePage, pageRows, hasNext);
    }

    private MatchPageResult buildLocalMatchPage(int page, String status, String keyword) {
        String needle = keyword != null ? keyword.trim().toLowerCase(Locale.ROOT) : "";
        List<Pertandingan> filtered = new ArrayList<>();
        for (Pertandingan entry : allMatchesCache) {
            boolean statusMatch = status == null || "SEMUA".equals(status)
                    || (entry.getStatusMatch() != null && entry.getStatusMatch().equalsIgnoreCase(status));
            boolean keywordMatch = needle.isEmpty()
                    || containsIgnoreCase(entry.getKodeMatch(), needle)
                    || containsIgnoreCase(entry.getBabak(), needle)
                    || containsIgnoreCase(entry.getNamaTimA(), needle)
                    || containsIgnoreCase(entry.getNamaTimB(), needle)
                    || containsIgnoreCase(entry.getNamaTurnamen(), needle);
            if (statusMatch && keywordMatch) {
                filtered.add(entry);
            }
        }
        int safePage = Math.max(0, page);
        int fromIndex = safePage * MATCH_PAGE_SIZE;
        if (fromIndex >= filtered.size() && !filtered.isEmpty()) {
            safePage = 0;
            fromIndex = 0;
        }
        int toIndex = Math.min(filtered.size(), fromIndex + MATCH_PAGE_SIZE);
        List<Pertandingan> slice = fromIndex < toIndex
                ? new ArrayList<>(filtered.subList(fromIndex, toIndex))
                : new ArrayList<>();
        boolean hasNext = toIndex < filtered.size();
        return new MatchPageResult(safePage, slice, hasNext);
    }

    private void applyMatchPageResult(MatchPageResult result) {
        currentMatchPage = result.page();
        displayedMatchesCache.clear();
        displayedMatchesCache.addAll(result.rows());
        view.setPertandinganList(displayedMatchesCache);

        int count = displayedMatchesCache.size();
        int startRow = count == 0 ? 0 : (currentMatchPage * MATCH_PAGE_SIZE) + 1;
        int endRow = count == 0 ? 0 : (startRow + count - 1);
        view.setMatchPaginationState(currentMatchPage + 1, startRow, endRow, currentMatchPage > 0, result.hasNext());
    }

    private static List<Pertandingan> fetchPertandinganPageFromServer(int limit, int offset,
                                                                     String status, String keyword)
            throws IOException, ApiException {
        StringBuilder path = new StringBuilder(PERTANDINGAN_ENDPOINT)
                .append("?limit=").append(limit)
                .append("&offset=").append(Math.max(0, offset));
        if (status != null && !status.isBlank() && !"SEMUA".equalsIgnoreCase(status)) {
            path.append("&status=").append(URLEncoder.encode(status.trim().toUpperCase(Locale.ROOT), StandardCharsets.UTF_8));
        }
        if (keyword != null && !keyword.isBlank()) {
            path.append("&q=").append(URLEncoder.encode(keyword.trim(), StandardCharsets.UTF_8));
        }
        List<Pertandingan> result = ApiClient.getInstance().get(path.toString(), PERTANDINGAN_LIST_TYPE);
        return result != null ? result : new ArrayList<>();
    }

    private void refreshBracketCards() {
        String turnamenFilter = view.getSelectedTurnamenFilter();
        TournamentDisplayConfig displayConfig = resolveTournamentDisplayConfig(turnamenFilter);
        currentFormatTurnamen = displayConfig.format();
        currentSingleElimination = displayConfig.singleElimination();

        boolean showKlasemen = currentFormatTurnamen != PengaturanTurnamen.FormatTurnamen.KNOCKOUT_ONLY;
        boolean showBracket = currentFormatTurnamen != PengaturanTurnamen.FormatTurnamen.LIGA_ONLY;
        view.setTournamentDisplayMode(showKlasemen, showBracket, currentSingleElimination);

        if (!showBracket) {
            currentBracketData = null;
            return;
        }

        String keyword = view.getKlasemenSearchKeyword().toLowerCase(Locale.ROOT);
        boolean filterAll = KompetisiPanel.ALL_TOURNAMENTS.equals(turnamenFilter);

        List<Pertandingan> candidatePlayoffs = allMatchesCache.stream()
                .filter(this::isPlayoffMatch)
                .filter(m -> filterAll || matchesTurnamen(m, turnamenFilter))
                .sorted(Comparator.comparingInt(Pertandingan::getId))
                .toList();

        String activeTournament = resolveBracketTournamentTitle(turnamenFilter, candidatePlayoffs, keyword);
        List<Pertandingan> playoffMatches = candidatePlayoffs.stream()
                .filter(m -> matchesTurnamen(m, activeTournament))
                .sorted(Comparator.comparingInt(Pertandingan::getId))
                .toList();
        if (playoffMatches.isEmpty()) {
            playoffMatches = candidatePlayoffs;
        }

        int bestOf = playoffMatches.stream()
                .mapToInt(Pertandingan::getBestOf)
                .filter(bo -> bo > 0)
                .findFirst()
                .orElse(5);
        String subtitle = activeTournament + " • BO" + bestOf;

        if (playoffMatches.isEmpty()) {
            currentBracketData = null;
            view.showBracketEmpty(subtitle, "Belum ada pertandingan playoffs untuk filter yang dipilih.");
            return;
        }

        Set<Pertandingan> usedMatches = new HashSet<>();

        // a. UB-SF1 & UB-SF2: prioritaskan kode/babak eksplisit, lalu fallback 2 match playoffs teratas
        Pertandingan ubSf1 = findUnusedBracketMatch(playoffMatches, usedMatches, SPEC_UB_SF1);
        if (ubSf1 != null) {
            usedMatches.add(ubSf1);
        }
        Pertandingan ubSf2 = findUnusedBracketMatch(playoffMatches, usedMatches, SPEC_UB_SF2);
        if (ubSf2 != null) {
            usedMatches.add(ubSf2);
        }
        if (ubSf1 == null || ubSf2 == null) {
            List<Pertandingan> ubSfs = playoffMatches.stream()
                    .filter(m -> !usedMatches.contains(m))
                    .filter(m -> containsIgnoreCase(m.getKodeMatch(), "UB-SF")
                            || containsIgnoreCase(m.getKodeMatch(), "UBSF")
                            || (containsIgnoreCase(m.getBabak(), "Upper") && containsIgnoreCase(m.getBabak(), "SF")))
                    .toList();
            for (Pertandingan candidate : ubSfs) {
                if (ubSf1 == null) {
                    ubSf1 = candidate;
                    usedMatches.add(candidate);
                } else if (ubSf2 == null) {
                    ubSf2 = candidate;
                    usedMatches.add(candidate);
                    break;
                }
            }
        }
        if (ubSf1 == null || ubSf2 == null) {
            for (Pertandingan candidate : playoffMatches) {
                if (usedMatches.contains(candidate) || isExplicitFinalOrLowerSlot(candidate)) {
                    continue;
                }
                if (ubSf1 == null) {
                    ubSf1 = candidate;
                    usedMatches.add(candidate);
                } else if (ubSf2 == null) {
                    ubSf2 = candidate;
                    usedMatches.add(candidate);
                    break;
                }
            }
        }

        // b. UB-FIN (atau FINAL pada Single Elimination): cocokkan pemenang SF1 vs SF2
        TeamRef sf1Winner = resolveWinner(ubSf1);
        TeamRef sf2Winner = resolveWinner(ubSf2);
        Pertandingan ubFin = findProgressionMatch(playoffMatches, usedMatches, SPEC_UB_FIN, sf1Winner, sf2Winner);
        if (ubFin != null) {
            usedMatches.add(ubFin);
        }

        PlayoffsBracketPanel.MatchSlot slotUbSf1 = buildSlot(ubSf1, SPEC_UB_SF1.defaultLabel(), "TBD A", "TBD B", bestOf);
        PlayoffsBracketPanel.MatchSlot slotUbSf2 = buildSlot(ubSf2, SPEC_UB_SF2.defaultLabel(), "TBD C", "TBD D", bestOf);
        PlayoffsBracketPanel.MatchSlot slotUbFin = buildSlot(
                ubFin,
                currentSingleElimination ? "FINAL" : SPEC_UB_FIN.defaultLabel(),
                sf1Winner != null ? sf1Winner.name() : "WINNER SF 1",
                sf2Winner != null ? sf2Winner.name() : "WINNER SF 2",
                bestOf);

        PlayoffsBracketPanel.MatchSlot slotLbR1 = null;
        PlayoffsBracketPanel.MatchSlot slotLbFin = null;
        if (!currentSingleElimination) {
            // c. LB-R1: cocokkan tim kalah UB-SF1 vs UB-SF2
            TeamRef sf1Loser = resolveLoser(ubSf1);
            TeamRef sf2Loser = resolveLoser(ubSf2);
            Pertandingan lbR1 = findProgressionMatch(playoffMatches, usedMatches, SPEC_LB_R1, sf1Loser, sf2Loser);
            if (lbR1 != null) {
                usedMatches.add(lbR1);
            }

            // d. LB-FIN: cocokkan tim kalah UB-FIN vs pemenang LB-R1
            TeamRef ubFinLoser = resolveLoser(ubFin);
            TeamRef lbR1Winner = resolveWinner(lbR1);
            Pertandingan lbFin = findProgressionMatch(playoffMatches, usedMatches, SPEC_LB_FIN, ubFinLoser, lbR1Winner);

            slotLbR1 = buildSlot(
                    lbR1,
                    SPEC_LB_R1.defaultLabel(),
                    sf1Loser != null ? sf1Loser.name() : "LOSER UB SF1",
                    sf2Loser != null ? sf2Loser.name() : "LOSER UB SF2",
                    bestOf);
            slotLbFin = buildSlot(
                    lbFin,
                    SPEC_LB_FIN.defaultLabel(),
                    ubFinLoser != null ? ubFinLoser.name() : "LOSER UB FINAL",
                    lbR1Winner != null ? lbR1Winner.name() : "WINNER LB R1",
                    bestOf);
        }

        PlayoffsBracketPanel.BracketData bracketData = new PlayoffsBracketPanel.BracketData(
                subtitle, slotUbSf1, slotUbSf2, slotUbFin, slotLbR1, slotLbFin);

        if (!keyword.isEmpty() && !matchesBracketFilter(bracketData, playoffMatches, keyword)) {
            currentBracketData = null;
            view.showBracketEmpty(subtitle, "Tidak ada pertandingan playoffs yang cocok dengan \"" + view.getKlasemenSearchKeyword() + "\".");
            return;
        }
        currentBracketData = bracketData;
        view.setBracketData(bracketData);
    }

    private TournamentDisplayConfig resolveTournamentDisplayConfig(String turnamenFilter) {
        if (turnamenFilter == null || KompetisiPanel.ALL_TOURNAMENTS.equals(turnamenFilter)) {
            return new TournamentDisplayConfig(PengaturanTurnamen.FormatTurnamen.LIGA_KNOCKOUT, false);
        }
        PengaturanTurnamen matched = allPengaturanCache.stream()
                .filter(p -> p.getNamaTurnamen() != null && p.getNamaTurnamen().equalsIgnoreCase(turnamenFilter))
                .findFirst()
                .orElse(null);

        boolean hasLigaFase = allFaseCache.stream()
                .anyMatch(f -> f.getNamaTurnamen() != null
                        && f.getNamaTurnamen().equalsIgnoreCase(turnamenFilter)
                        && "LIGA".equalsIgnoreCase(f.getTipeFase()));
        boolean hasKnockoutFase = allFaseCache.stream()
                .anyMatch(f -> f.getNamaTurnamen() != null
                        && f.getNamaTurnamen().equalsIgnoreCase(turnamenFilter)
                        && "KNOCKOUT".equalsIgnoreCase(f.getTipeFase()))
                || allMatchesCache.stream().anyMatch(m -> isPlayoffMatch(m) && matchesTurnamen(m, turnamenFilter));
        boolean hasLowerMatch = allMatchesCache.stream()
                .filter(m -> isPlayoffMatch(m) && matchesTurnamen(m, turnamenFilter))
                .anyMatch(m -> containsIgnoreCase(m.getKodeMatch(), "LB-") || containsIgnoreCase(m.getBabak(), "lower"));

        PengaturanTurnamen.FormatTurnamen format;
        if (matched != null) {
            boolean explicitFormat = matched.getFormatTurnamen() != null && !matched.getFormatTurnamen().isBlank();
            if (explicitFormat || matched.getBoLiga() <= 0 || matched.getBoPlayoff() <= 0) {
                format = matched.resolveFormatTurnamen();
            } else if (hasLigaFase && !hasKnockoutFase) {
                format = PengaturanTurnamen.FormatTurnamen.LIGA_ONLY;
            } else if (!hasLigaFase && hasKnockoutFase) {
                format = PengaturanTurnamen.FormatTurnamen.KNOCKOUT_ONLY;
            } else {
                format = matched.resolveFormatTurnamen();
            }
        } else if (hasLigaFase && !hasKnockoutFase) {
            format = PengaturanTurnamen.FormatTurnamen.LIGA_ONLY;
        } else if (!hasLigaFase && hasKnockoutFase) {
            format = PengaturanTurnamen.FormatTurnamen.KNOCKOUT_ONLY;
        } else {
            format = PengaturanTurnamen.FormatTurnamen.LIGA_KNOCKOUT;
        }

        PengaturanTurnamen.SistemEliminasi explicitElim = matched != null
                ? PengaturanTurnamen.SistemEliminasi.fromCode(matched.getSistemEliminasi())
                : null;
        PengaturanTurnamen.SistemEliminasi faseNameElim = resolveEliminasiFromFaseName(turnamenFilter);

        boolean singleElim;
        if (format == PengaturanTurnamen.FormatTurnamen.LIGA_ONLY) {
            singleElim = false;
        } else if (explicitElim != null) {
            singleElim = explicitElim == PengaturanTurnamen.SistemEliminasi.SINGLE;
        } else if (faseNameElim != null) {
            singleElim = faseNameElim == PengaturanTurnamen.SistemEliminasi.SINGLE;
        } else if (hasLowerMatch) {
            singleElim = false;
        } else if (matched != null) {
            singleElim = matched.resolveSistemEliminasi() == PengaturanTurnamen.SistemEliminasi.SINGLE;
        } else {
            singleElim = hasKnockoutFase;
        }
        return new TournamentDisplayConfig(format, singleElim);
    }

    private PengaturanTurnamen.SistemEliminasi resolveEliminasiFromFaseName(String turnamenFilter) {
        for (FaseKompetisi f : allFaseCache) {
            if (f.getNamaTurnamen() == null || !f.getNamaTurnamen().equalsIgnoreCase(turnamenFilter)) {
                continue;
            }
            if (!"KNOCKOUT".equalsIgnoreCase(f.getTipeFase()) && !containsIgnoreCase(f.getNamaFase(), "knockout")) {
                continue;
            }
            String namaFase = f.getNamaFase();
            if (containsIgnoreCase(namaFase, "single elimination")) {
                return PengaturanTurnamen.SistemEliminasi.SINGLE;
            }
            if (containsIgnoreCase(namaFase, "upper & lower")
                    || containsIgnoreCase(namaFase, "double elimination")) {
                return PengaturanTurnamen.SistemEliminasi.DOUBLE;
            }
        }
        return null;
    }

    private boolean isPlayoffMatch(Pertandingan m) {
        if (m.getKodeMatch() != null && m.getKodeMatch().toUpperCase(Locale.ROOT).startsWith("PO-")) {
            return true;
        }
        if ("KNOCKOUT".equalsIgnoreCase(m.getTipeFase())) {
            return true;
        }
        return containsIgnoreCase(m.getNamaFase(), "playoff")
                || containsIgnoreCase(m.getNamaFase(), "knockout")
                || containsIgnoreCase(m.getBabak(), "upper")
                || containsIgnoreCase(m.getBabak(), "lower");
    }

    private static boolean hasUpperOrLowerBracketInfo(Pertandingan m) {
        return containsIgnoreCase(m.getKodeMatch(), "UB-")
                || containsIgnoreCase(m.getKodeMatch(), "LB-")
                || containsIgnoreCase(m.getBabak(), "upper")
                || containsIgnoreCase(m.getBabak(), "lower")
                || containsIgnoreCase(m.getNamaFase(), "playoff");
    }

    private boolean matchesTurnamen(Pertandingan m, String turnamenFilter) {
        if (turnamenFilter == null || turnamenFilter.isBlank()) {
            return false;
        }
        String mTurnamen = resolveMatchTournamentName(m);
        return mTurnamen != null && mTurnamen.equalsIgnoreCase(turnamenFilter);
    }

    private String resolveBracketTournamentTitle(String turnamenFilter,
                                                 List<Pertandingan> playoffMatches,
                                                 String keyword) {
        if (!KompetisiPanel.ALL_TOURNAMENTS.equals(turnamenFilter)) {
            return turnamenFilter;
        }
        if (keyword != null && !keyword.isEmpty()) {
            for (Pertandingan m : playoffMatches) {
                if (hasUpperOrLowerBracketInfo(m) && matchesAnyKeywordField(m, keyword)) {
                    String name = resolveMatchTournamentName(m);
                    if (name != null) {
                        return name;
                    }
                }
            }
            for (Pertandingan m : playoffMatches) {
                if (matchesAnyKeywordField(m, keyword)) {
                    String name = resolveMatchTournamentName(m);
                    if (name != null) {
                        return name;
                    }
                }
            }
        }
        // Prioritaskan turnamen yang memang memiliki bagan Upper/Lower Bracket
        for (Pertandingan m : playoffMatches) {
            if (hasUpperOrLowerBracketInfo(m)) {
                String name = resolveMatchTournamentName(m);
                if (name != null) {
                    return name;
                }
            }
        }
        for (Pertandingan m : playoffMatches) {
            String name = resolveMatchTournamentName(m);
            if (name != null) {
                return name;
            }
        }
        return "Polindra Esports League S1";
    }

    private static boolean matchesAnyKeywordField(Pertandingan m, String keyword) {
        return containsIgnoreCase(m.getNamaTurnamen(), keyword)
                || containsIgnoreCase(m.getNamaTimA(), keyword)
                || containsIgnoreCase(m.getNamaTimB(), keyword)
                || containsIgnoreCase(m.getBabak(), keyword)
                || containsIgnoreCase(m.getKodeMatch(), keyword);
    }

    private String resolveMatchTournamentName(Pertandingan m) {
        if (m.getNamaTurnamen() != null && !m.getNamaTurnamen().isBlank()) {
            return m.getNamaTurnamen();
        }
        for (FaseKompetisi f : allFaseCache) {
            if (f.getId() == m.getIdFase() && f.getNamaTurnamen() != null && !f.getNamaTurnamen().isBlank()) {
                return f.getNamaTurnamen();
            }
        }
        return null;
    }

    private static Pertandingan findUnusedBracketMatch(List<Pertandingan> matches,
                                                       Set<Pertandingan> used,
                                                       BracketSlotSpec spec) {
        for (Pertandingan m : matches) {
            if (!used.contains(m) && matchesSlotSpec(m, spec)) {
                return m;
            }
        }
        return null;
    }

    private static boolean matchesSlotSpec(Pertandingan m, BracketSlotSpec spec) {
        return containsIgnoreCase(m.getKodeMatch(), spec.primaryKode())
                || containsIgnoreCase(m.getKodeMatch(), spec.altKode())
                || containsIgnoreCase(m.getBabak(), spec.babakToken());
    }

    private static boolean isExplicitFinalOrLowerSlot(Pertandingan m) {
        return matchesSlotSpec(m, SPEC_UB_FIN)
                || matchesSlotSpec(m, SPEC_LB_R1)
                || matchesSlotSpec(m, SPEC_LB_FIN);
    }

    private static Pertandingan findProgressionMatch(List<Pertandingan> matches,
                                                     Set<Pertandingan> used,
                                                     BracketSlotSpec spec,
                                                     TeamRef expectedA,
                                                     TeamRef expectedB) {
        if (expectedA != null && expectedB != null) {
            for (Pertandingan m : matches) {
                if (!used.contains(m) && matchesSlotSpec(m, spec) && matchesTeamPair(m, expectedA, expectedB)) {
                    return m;
                }
            }
            for (Pertandingan m : matches) {
                if (!used.contains(m) && matchesTeamPair(m, expectedA, expectedB)) {
                    return m;
                }
            }
            return null;
        }
        for (Pertandingan m : matches) {
            if (used.contains(m) || !matchesSlotSpec(m, spec)) {
                continue;
            }
            if (isBlankOrPlaceholder(m.getNamaTimA()) || isBlankOrPlaceholder(m.getNamaTimB())) {
                continue;
            }
            boolean compatibleA = expectedA == null || containsTeam(m, expectedA);
            boolean compatibleB = expectedB == null || containsTeam(m, expectedB);
            if (compatibleA && compatibleB) {
                return m;
            }
        }
        return null;
    }

    private static boolean matchesTeamPair(Pertandingan m, TeamRef first, TeamRef second) {
        return (matchesSide(m.getIdTimA(), m.getNamaTimA(), first)
                && matchesSide(m.getIdTimB(), m.getNamaTimB(), second))
                || (matchesSide(m.getIdTimA(), m.getNamaTimA(), second)
                && matchesSide(m.getIdTimB(), m.getNamaTimB(), first));
    }

    private static boolean containsTeam(Pertandingan m, TeamRef target) {
        return matchesSide(m.getIdTimA(), m.getNamaTimA(), target)
                || matchesSide(m.getIdTimB(), m.getNamaTimB(), target);
    }

    private static boolean matchesSide(int sideId, String sideName, TeamRef target) {
        if (target == null) {
            return false;
        }
        if (target.id() > 0 && sideId > 0) {
            return target.id() == sideId;
        }
        return sideName != null && !isBlankOrPlaceholder(sideName)
                && sideName.trim().equalsIgnoreCase(target.name().trim());
    }

    private static PlayoffsBracketPanel.MatchSlot buildSlot(Pertandingan match, String defaultCode,
                                                            String fallbackA, String fallbackB, int defaultBo) {
        if (match == null) {
            return new PlayoffsBracketPanel.MatchSlot(
                    defaultCode, "TBD", defaultBo, Pertandingan.STATUS_TERJADWAL,
                    fallbackA, fallbackB, 0, 0, "-", "-");
        }
        String label = match.getKodeMatch() != null && !match.getKodeMatch().isBlank()
                ? match.getKodeMatch()
                : defaultCode;
        String teamA = isBlankOrPlaceholder(match.getNamaTimA()) ? fallbackA : match.getNamaTimA();
        String teamB = isBlankOrPlaceholder(match.getNamaTimB()) ? fallbackB : match.getNamaTimB();
        String status = match.getStatusMatch() != null ? match.getStatusMatch() : Pertandingan.STATUS_TERJADWAL;
        boolean showScores = Pertandingan.STATUS_LIVE.equalsIgnoreCase(status)
                || Pertandingan.STATUS_SELESAI.equalsIgnoreCase(status);
        String scoreTextA = showScores && !isBlankOrPlaceholder(teamA) ? String.valueOf(match.getSkorA()) : "-";
        String scoreTextB = showScores && !isBlankOrPlaceholder(teamB) ? String.valueOf(match.getSkorB()) : "-";

        return new PlayoffsBracketPanel.MatchSlot(
                label,
                formatTimeShort(match.getWaktu()),
                match.getBestOf() > 0 ? match.getBestOf() : defaultBo,
                status,
                teamA,
                teamB,
                match.getSkorA(),
                match.getSkorB(),
                scoreTextA,
                scoreTextB);
    }

    private static TeamRef resolveWinner(Pertandingan m) {
        if (m == null || !m.isSelesai()) {
            return null;
        }
        if (m.isTimAMenang() && !isBlankOrPlaceholder(m.getNamaTimA())) {
            return new TeamRef(m.getIdTimA(), m.getNamaTimA());
        }
        if (m.isTimBMenang() && !isBlankOrPlaceholder(m.getNamaTimB())) {
            return new TeamRef(m.getIdTimB(), m.getNamaTimB());
        }
        if (!isBlankOrPlaceholder(m.getNamaPemenang())) {
            int winnerId = m.getIdPemenang() != null ? m.getIdPemenang() : 0;
            return new TeamRef(winnerId, m.getNamaPemenang());
        }
        return null;
    }

    private static TeamRef resolveLoser(Pertandingan m) {
        if (m == null || !m.isSelesai()) {
            return null;
        }
        if (m.isTimAMenang() && !isBlankOrPlaceholder(m.getNamaTimB())) {
            return new TeamRef(m.getIdTimB(), m.getNamaTimB());
        }
        if (m.isTimBMenang() && !isBlankOrPlaceholder(m.getNamaTimA())) {
            return new TeamRef(m.getIdTimA(), m.getNamaTimA());
        }
        return null;
    }

    private static boolean isBlankOrPlaceholder(String name) {
        if (name == null || name.isBlank() || "-".equals(name.trim())) {
            return true;
        }
        String upper = name.trim().toUpperCase(Locale.ROOT);
        return "TBD".equals(upper) || upper.startsWith("WINNER ") || upper.startsWith("LOSER ");
    }

    private static String formatTimeShort(String waktu) {
        if (waktu == null || waktu.isBlank() || "-".equals(waktu.trim())) {
            return "TBD";
        }
        String trimmed = waktu.trim();
        return trimmed.length() >= 5 ? trimmed.substring(0, 5) : trimmed;
    }

    private boolean matchesBracketFilter(PlayoffsBracketPanel.BracketData data,
                                         List<Pertandingan> playoffMatches,
                                         String needle) {
        for (Pertandingan m : playoffMatches) {
            if (containsIgnoreCase(m.getNamaTurnamen(), needle)
                    || containsIgnoreCase(m.getNamaFase(), needle)
                    || containsIgnoreCase(m.getBabak(), needle)
                    || containsIgnoreCase(m.getKodeMatch(), needle)) {
                return true;
            }
            for (FaseKompetisi f : allFaseCache) {
                if (f.getId() == m.getIdFase()
                        && (containsIgnoreCase(f.getNamaTurnamen(), needle)
                        || containsIgnoreCase(f.getNamaGame(), needle)
                        || containsIgnoreCase(f.getSingkatanGame(), needle))) {
                    return true;
                }
            }
        }
        return slotContains(data.ubSf1(), needle)
                || slotContains(data.ubSf2(), needle)
                || slotContains(data.ubFin(), needle)
                || slotContains(data.lbR1(), needle)
                || slotContains(data.lbFin(), needle);
    }

    private static boolean slotContains(PlayoffsBracketPanel.MatchSlot slot, String needle) {
        return slot != null && (containsIgnoreCase(slot.teamA(), needle)
                || containsIgnoreCase(slot.teamB(), needle)
                || containsIgnoreCase(slot.label(), needle));
    }

    private void handleExportFasePdf() {
        List<FaseKompetisi> snapshot = List.copyOf(allFaseCache);
        String printedBy = resolvePrintedBy();
        String role = resolveUserRole();
        String fileName = "SI-PEKA_Laporan_Fase_Kompetisi_" + LocalDate.now().format(FILE_DATE_FMT) + ".pdf";
        exportPdfAsync(fileName, "Laporan Fase Kompetisi",
                () -> faseReportBuilder.build(new FaseKompetisiReportBuilder.Input(snapshot, printedBy, role)));
    }

    private void handleExportPertandinganPdf() {
        List<Pertandingan> snapshot = displayedMatchesCache.stream().map(Pertandingan::new).toList();
        String status = view.getSelectedStatusFilter();
        String keyword = view.getPertandinganSearchKeyword();
        String filterDesc = (status != null ? status : "SEMUA")
                + (keyword.isEmpty() ? "" : " | Cari: \"" + keyword + "\"")
                + " | Halaman " + (currentMatchPage + 1);
        String printedBy = resolvePrintedBy();
        String role = resolveUserRole();
        String fileName = "SI-PEKA_Laporan_Pertandingan_" + LocalDate.now().format(FILE_DATE_FMT) + ".pdf";
        exportPdfAsync(fileName, "Laporan Pertandingan",
                () -> pertandinganReportBuilder.build(
                        new PertandinganReportBuilder.Input(snapshot, filterDesc, printedBy, role)));
    }

    private void handleExportKlasemenBracketPdf() {
        List<KlasemenBracketReportBuilder.StandingEntry> standingSnapshot = List.copyOf(displayedKlasemenEntries);
        List<KlasemenBracketReportBuilder.BracketSlotEntry> bracketSnapshot =
                toBracketSlotEntries(currentBracketData, currentSingleElimination);
        String bracketSubtitle = currentBracketData != null ? currentBracketData.subtitle() : "Playoffs Bracket";
        String activeTournament = view.getSelectedTurnamenFilter();
        String keyword = view.getKlasemenSearchKeyword();
        PengaturanTurnamen.FormatTurnamen formatSnapshot = currentFormatTurnamen;
        boolean singleElimSnapshot = currentSingleElimination;
        String printedBy = resolvePrintedBy();
        String role = resolveUserRole();
        String fileName = "SI-PEKA_Laporan_Klasemen_Bracket_" + LocalDate.now().format(FILE_DATE_FMT) + ".pdf";
        exportPdfAsync(fileName, "Laporan Klasemen & Bracket",
                () -> klasemenReportBuilder.build(new KlasemenBracketReportBuilder.Input(
                        standingSnapshot, bracketSnapshot, bracketSubtitle,
                        activeTournament, keyword, printedBy, role,
                        formatSnapshot, singleElimSnapshot)));
    }

    private void exportPdfAsync(String defaultFileName, String label, Supplier<ReportDocument> docSupplier) {
        File targetFile = view.promptSavePdfFile(defaultFileName).orElse(null);
        if (targetFile == null) {
            return;
        }
        view.setExportPdfEnabled(false);
        view.setStatus("Menyiapkan " + label + " (PDF)...", UiTheme.TEXT_MUTED);

        ApiWorker.run(() -> {
                    ReportDocument document = docSupplier.get();
                    reportExporter.export(document, targetFile.toPath());
                    return targetFile;
                },
                savedFile -> {
                    view.setExportPdfEnabled(true);
                    view.setStatus("● " + label + " tersimpan (" + savedFile.getName() + ")", UiTheme.SUCCESS);
                    view.showPdfExportSuccessDialog(savedFile);
                },
                error -> {
                    view.setExportPdfEnabled(true);
                    LOGGER.log(Level.WARNING, "Gagal membuat " + label + " PDF", error);
                    String msg = ErrorHandler.describe(error);
                    view.setStatus(msg, UiTheme.DANGER);
                    view.showErrorDialog("Gagal Export PDF", msg);
                });
    }

    private static List<KlasemenBracketReportBuilder.BracketSlotEntry> toBracketSlotEntries(
            PlayoffsBracketPanel.BracketData data, boolean singleElimination) {
        if (data == null) {
            return List.of();
        }
        List<KlasemenBracketReportBuilder.BracketSlotEntry> list = new ArrayList<>(5);
        addSlotIfPresent(list, singleElimination ? "SF-1" : "UB-SF1", data.ubSf1());
        addSlotIfPresent(list, singleElimination ? "SF-2" : "UB-SF2", data.ubSf2());
        addSlotIfPresent(list, singleElimination ? "FINAL" : "UB-FIN", data.ubFin());
        if (!singleElimination) {
            addSlotIfPresent(list, "LB-R1", data.lbR1());
            addSlotIfPresent(list, "LB-FIN", data.lbFin());
        }
        return list;
    }

    private static void addSlotIfPresent(List<KlasemenBracketReportBuilder.BracketSlotEntry> target,
                                         String slotName,
                                         PlayoffsBracketPanel.MatchSlot slot) {
        if (slot == null) {
            return;
        }
        target.add(new KlasemenBracketReportBuilder.BracketSlotEntry(
                slotName,
                slot.label(),
                slot.timeLabel(),
                slot.bestOf(),
                slot.teamA(),
                slot.teamB(),
                slot.scoreTextA(),
                slot.scoreTextB(),
                slot.status()
        ));
    }

    private static String resolvePrintedBy() {
        if (Session.getNama() != null && !Session.getNama().isBlank()) {
            return Session.getNama();
        }
        if (Session.getUsername() != null && !Session.getUsername().isBlank()) {
            return Session.getUsername();
        }
        return "Panitia SI-PEKA";
    }

    private static String resolveUserRole() {
        return Session.getRole() != null && !Session.getRole().isBlank() ? Session.getRole() : "Admin";
    }

    private void handleUpdateScore() {
        Integer selectedId = view.getSelectedMatchId().orElse(null);
        if (selectedId == null) {
            view.showInfoDialog("Informasi", "Pilih satu pertandingan pada tabel terlebih dahulu.");
            return;
        }
        Pertandingan entry = displayedMatchesCache.stream()
                .filter(m -> m.getId() == selectedId)
                .findFirst()
                .orElseGet(() -> allMatchesCache.stream()
                        .filter(m -> m.getId() == selectedId)
                        .findFirst()
                        .orElse(null));
        if (entry == null) {
            return;
        }

        view.promptUpdateScore(entry).ifPresent(input -> submitScoreUpdate(entry, input));
    }

    private void submitScoreUpdate(Pertandingan entry, KompetisiPanel.ScoreUpdateInput input) {
        try {
            validateScoreInput(entry, input);
        } catch (ValidationException e) {
            view.setStatus(e.getMessage(), UiTheme.WARNING);
            view.showWarningDialog("Validasi Skor", e.getMessage());
            return;
        }

        Pertandingan payload = new Pertandingan(entry);
        payload.setSkorA(input.skorA());
        payload.setSkorB(input.skorB());
        payload.setStatusMatch(input.statusMatch());
        payload.setIdPemenang(null);

        ApiWorker.run(() -> {
                    pertandinganService.update(payload);
                    return null;
                },
                ignored -> {
                    updateEntryLocally(entry, input.skorA(), input.skorB(), input.statusMatch());
                    view.setStatus("● Skor " + entry.getKodeMatch() + " disimpan ke server ("
                            + input.skorA() + " - " + input.skorB() + ")", UiTheme.SUCCESS);
                    reload();
                },
                error -> {
                    LOGGER.log(Level.WARNING, "Gagal update skor pertandingan #" + entry.getId(), error);
                    boolean offlineOk = sampleMode
                            ? ErrorHandler.canUseSampleData(error)
                            : ErrorHandler.isServiceUnavailable(error);
                    if (offlineOk) {
                        sampleMode = true;
                        updateEntryLocally(entry, input.skorA(), input.skorB(), input.statusMatch());
                        view.setStatus("● Skor " + entry.getKodeMatch() + " diperbarui lokal ("
                                + input.skorA() + " - " + input.skorB() + " — mode offline)", UiTheme.WARNING);
                    } else {
                        view.showErrorDialog("Gagal Update Skor", ErrorHandler.describe(error));
                    }
                });
    }

    private static void validateScoreInput(Pertandingan entry, KompetisiPanel.ScoreUpdateInput input)
            throws ValidationException {
        if (input.skorA() < 0 || input.skorB() < 0) {
            throw new ValidationException("Skor pertandingan tidak boleh bernilai negatif.");
        }
        String status = input.statusMatch() != null ? input.statusMatch().trim().toUpperCase(Locale.ROOT) : "";
        if (!VALID_STATUS.contains(status)) {
            throw new ValidationException("Status match harus TERJADWAL, LIVE, atau SELESAI.");
        }
        if (Pertandingan.STATUS_SELESAI.equals(status) && input.skorA() == input.skorB()) {
            throw new ValidationException("Pertandingan berstatus SELESAI harus memiliki pemenang (skor tidak boleh seri).");
        }
        if (entry.getIdFase() <= 0 || entry.getIdTimA() <= 0 || entry.getIdTimB() <= 0) {
            throw new ValidationException("Data fase atau tim pertandingan tidak valid.");
        }
    }

    private void updateEntryLocally(Pertandingan entry, int newA, int newB, String newStatus) {
        applyScoreFields(entry, newA, newB, newStatus);
        for (Pertandingan cached : allMatchesCache) {
            if (cached != entry && cached.getId() == entry.getId()) {
                applyScoreFields(cached, newA, newB, newStatus);
            }
        }
        for (Pertandingan shown : displayedMatchesCache) {
            if (shown != entry && shown.getId() == entry.getId()) {
                applyScoreFields(shown, newA, newB, newStatus);
            }
        }
        view.setPertandinganList(displayedMatchesCache);
        refreshBracketCards();
    }

    private static void applyScoreFields(Pertandingan target, int newA, int newB, String newStatus) {
        target.setSkorA(newA);
        target.setSkorB(newB);
        target.setStatusMatch(newStatus);
        if (Pertandingan.STATUS_SELESAI.equals(newStatus)) {
            target.setNamaPemenang(newA > newB ? target.getNamaTimA() : (newB > newA ? target.getNamaTimB() : "-"));
        } else {
            target.setNamaPemenang("-");
        }
    }

    private static KompetisiSnapshot sampleSnapshot() {
        List<FaseKompetisi> fase = List.of(
                new FaseKompetisi(1, 1, "Polindra Esports League S1 (MLBB)", "Regular Season (Liga)", "LIGA", 1, "SELESAI"),
                new FaseKompetisi(2, 1, "Polindra Esports League S1 (MLBB)", "Playoffs (Upper & Lower Bracket)", "KNOCKOUT", 2, "BERLANGSUNG"),
                new FaseKompetisi(3, 2, "Polindra Valorant Cup 2026", "Babak Gugur Utama", "KNOCKOUT", 1, "BELUM_MULAI")
        );

        List<Pertandingan> matches = List.of(
                sampleMatch(1, 1, "REG-W1-M01", "Regular Season (Liga)", "Week 1 - Day 1", "2026-11-14", "13:00:00", 1, "Polindra Phoenix", 2, "Indramayu Garuda", 2, 0, 3, "SELESAI", "Polindra Phoenix"),
                sampleMatch(2, 1, "REG-W1-M02", "Regular Season (Liga)", "Week 1 - Day 1", "2026-11-14", "15:30:00", 3, "Cyber Pantura", 4, "Cimanuk Esports", 2, 1, 3, "SELESAI", "Cyber Pantura"),
                sampleMatch(3, 1, "REG-W1-M03", "Regular Season (Liga)", "Week 1 - Day 2", "2026-11-15", "13:00:00", 5, "Cantigi Knight", 6, "Bima Sakti Squad", 1, 2, 3, "SELESAI", "Bima Sakti Squad"),
                sampleMatch(4, 1, "REG-W2-M04", "Regular Season (Liga)", "Week 2 - Day 1", "2026-11-21", "13:00:00", 1, "Polindra Phoenix", 3, "Cyber Pantura", 2, 1, 3, "SELESAI", "Polindra Phoenix"),
                sampleMatch(5, 1, "REG-W2-M05", "Regular Season (Liga)", "Week 2 - Day 1", "2026-11-21", "15:30:00", 2, "Indramayu Garuda", 4, "Cimanuk Esports", 2, 0, 3, "SELESAI", "Indramayu Garuda"),
                sampleMatch(6, 1, "REG-W2-M06", "Regular Season (Liga)", "Week 2 - Day 2", "2026-11-22", "13:00:00", 1, "Polindra Phoenix", 6, "Bima Sakti Squad", 2, 0, 3, "SELESAI", "Polindra Phoenix"),
                sampleMatch(7, 2, "PO-UB-SF1", "Playoffs (Upper & Lower Bracket)", "Upper Bracket SF 1", "2026-12-05", "14:00:00", 1, "Polindra Phoenix", 6, "Bima Sakti Squad", 3, 1, 5, "SELESAI", "Polindra Phoenix"),
                sampleMatch(8, 2, "PO-UB-SF2", "Playoffs (Upper & Lower Bracket)", "Upper Bracket SF 2", "2026-12-05", "17:00:00", 3, "Cyber Pantura", 2, "Indramayu Garuda", 2, 3, 5, "SELESAI", "Indramayu Garuda"),
                sampleMatch(9, 2, "PO-LB-R1", "Playoffs (Upper & Lower Bracket)", "Lower Bracket R1", "2026-12-06", "14:00:00", 6, "Bima Sakti Squad", 3, "Cyber Pantura", 1, 2, 5, "LIVE", "-"),
                sampleMatch(10, 2, "PO-UB-FIN", "Playoffs (Upper & Lower Bracket)", "Upper Bracket Final", "2026-12-06", "18:30:00", 1, "Polindra Phoenix", 2, "Indramayu Garuda", 0, 0, 5, "TERJADWAL", "-")
        );

        List<Klasemen> klasemen = List.of(
                sampleKlasemen(1, 1, 1, "Polindra Phoenix", "PLX", 3, 3, 0, 6, 1, 5, 3),
                sampleKlasemen(2, 1, 2, "Indramayu Garuda", "IDG", 2, 1, 1, 2, 2, 0, 1),
                sampleKlasemen(3, 1, 3, "Cyber Pantura", "CYP", 2, 1, 1, 3, 3, 0, 1),
                sampleKlasemen(4, 1, 6, "Bima Sakti Squad", "BSS", 2, 1, 1, 2, 3, -1, 1),
                sampleKlasemen(5, 1, 5, "Cantigi Knight", "CTK", 1, 0, 1, 1, 2, -1, 0),
                sampleKlasemen(6, 1, 4, "Cimanuk Esports", "CMK", 2, 0, 2, 1, 4, -3, 0)
        );

        List<PengaturanTurnamen> pengaturan = List.of(
                new PengaturanTurnamen(1, 1, "MLBB", "Polindra Esports League S1 (MLBB)", 1, 0, 0, 3, 5, 4, "127.0.0.1", 3000),
                new PengaturanTurnamen(2, 2, "VAL", "Polindra Valorant Cup 2026", 3, 1, 0, 1, 3, 4, "127.0.0.1", 3000)
        );

        return new KompetisiSnapshot(
                fase,
                matches,
                new MatchPageResult(0, new ArrayList<>(matches), false),
                klasemen,
                pengaturan);
    }

    private static Pertandingan sampleMatch(int id, int idFase, String kodeMatch, String namaFase, String babak,
                                            String tanggal, String waktu, int idTimA, String namaTimA, int idTimB,
                                            String namaTimB, int skorA, int skorB, int bestOf, String statusMatch,
                                            String namaPemenang) {
        Pertandingan p = new Pertandingan(id, idFase, kodeMatch, namaFase, babak, tanggal, waktu,
                idTimA, namaTimA, idTimB, namaTimB, skorA, skorB, bestOf, statusMatch, namaPemenang);
        p.setNamaTurnamen("Polindra Esports League S1 (MLBB)");
        return p;
    }

    private static Klasemen sampleKlasemen(int id, int idFase, int idTim, String namaTim, String tag,
                                           int main, int menang, int kalah, int gw, int gl, int net, int poin) {
        Klasemen k = new Klasemen(id, idFase, idTim, namaTim, main, menang, kalah, gw, gl, net, poin, 4);
        k.setSingkatanTim(tag);
        k.setNamaTurnamen("Polindra Esports League S1 (MLBB)");
        k.setNamaFase("Regular Season (Liga)");
        return k;
    }

    public KompetisiPanel getView() {
        return view;
    }

    @FunctionalInterface
    public interface PertandinganPageFetcher {
        List<Pertandingan> fetch(int limit, int offset, String status, String keyword)
                throws IOException, ApiException;
    }

    private record MatchPageResult(
            int page,
            List<Pertandingan> rows,
            boolean hasNext) {
    }

    private record TeamRef(int id, String name) {
    }

    private record BracketSlotSpec(
            String defaultLabel,
            String primaryKode,
            String altKode,
            String babakToken) {
    }

    private record KompetisiSnapshot(
            List<FaseKompetisi> faseList,
            List<Pertandingan> matchList,
            MatchPageResult matchPage,
            List<Klasemen> klasemenList,
            List<PengaturanTurnamen> pengaturanList) {
    }

    private record TournamentDisplayConfig(
            PengaturanTurnamen.FormatTurnamen format,
            boolean singleElimination) {
    }
}
