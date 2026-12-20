package com.sipeka.client.controller;

import com.google.gson.reflect.TypeToken;
import com.sipeka.client.api.ApiClient;
import com.sipeka.client.api.ApiException;
import com.sipeka.client.model.FaseKompetisi;
import com.sipeka.client.model.Klasemen;
import com.sipeka.client.model.PengaturanTurnamen;
import com.sipeka.client.model.Pertandingan;
import com.sipeka.client.service.CrudService;
import com.sipeka.client.util.ErrorHandler;
import com.sipeka.client.util.UiTheme;
import com.sipeka.client.util.ValidationException;
import com.sipeka.client.view.KompetisiPanel;
import com.sipeka.client.view.component.PlayoffsBracketPanel;
import com.sipeka.client.view.component.SimpleDocumentListener;
import com.sipeka.client.worker.ApiWorker;

import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Controller MVC untuk Modul 3 — Kompetisi:
 * mengelola pemanggilan API (/api/fase, /api/pertandingan, /api/klasemen) via {@link ApiWorker},
 * pemfilteran &amp; pencarian klasemen, pembaruan skor, serta fallback data sampel.
 */
public final class KompetisiController {
    private static final String FASE_ENDPOINT = "/fase";
    private static final String PERTANDINGAN_ENDPOINT = "/pertandingan";
    private static final String KLASEMEN_ENDPOINT = "/klasemen";
    private static final String PENGATURAN_ENDPOINT = "/pengaturan";
    private static final Type KLASEMEN_LIST_TYPE = TypeToken.getParameterized(List.class, Klasemen.class).getType();
    private static final Set<String> VALID_STATUS = Set.of(
            Pertandingan.STATUS_TERJADWAL,
            Pertandingan.STATUS_LIVE,
            Pertandingan.STATUS_SELESAI
    );

    private final KompetisiPanel view;
    private final CrudService<FaseKompetisi> faseService;
    private final CrudService<Pertandingan> pertandinganService;
    private final CrudService<Klasemen> klasemenService;
    private final CrudService<PengaturanTurnamen> pengaturanService;

    private final List<FaseKompetisi> allFaseCache = new ArrayList<>();
    private final List<Pertandingan> allMatchesCache = new ArrayList<>();
    private final List<Klasemen> allKlasemenCache = new ArrayList<>();
    private final List<PengaturanTurnamen> allPengaturanCache = new ArrayList<>();
    private ApiWorker<List<Klasemen>> klasemenSearchWorker;
    private boolean updatingTurnamenOptions;
    private boolean loading;
    private boolean reloadPending;
    private boolean sampleMode;

    public KompetisiController(KompetisiPanel view) {
        this(view,
                new CrudService<>(FASE_ENDPOINT, FaseKompetisi.class),
                new CrudService<>(PERTANDINGAN_ENDPOINT, Pertandingan.class),
                new CrudService<>(KLASEMEN_ENDPOINT, Klasemen.class),
                new CrudService<>(PENGATURAN_ENDPOINT, PengaturanTurnamen.class));
    }

    public KompetisiController(KompetisiPanel view,
                               CrudService<FaseKompetisi> faseService,
                               CrudService<Pertandingan> pertandinganService,
                               CrudService<Klasemen> klasemenService) {
        this(view, faseService, pertandinganService, klasemenService,
                new CrudService<>(PENGATURAN_ENDPOINT, PengaturanTurnamen.class));
    }

    public KompetisiController(KompetisiPanel view,
                               CrudService<FaseKompetisi> faseService,
                               CrudService<Pertandingan> pertandinganService,
                               CrudService<Klasemen> klasemenService,
                               CrudService<PengaturanTurnamen> pengaturanService) {
        this.view = Objects.requireNonNull(view, "view");
        this.faseService = Objects.requireNonNull(faseService, "faseService");
        this.pertandinganService = Objects.requireNonNull(pertandinganService, "pertandinganService");
        this.klasemenService = Objects.requireNonNull(klasemenService, "klasemenService");
        this.pengaturanService = Objects.requireNonNull(pengaturanService, "pengaturanService");
        setupEventHandlers();
        loadInitialData();
    }

    private void setupEventHandlers() {
        view.getBtnRefresh().addActionListener(e -> reload());
        view.getCbFilterStatus().addActionListener(e -> applyMatchFilter());
        view.getBtnUpdateSkor().addActionListener(e -> handleUpdateScore());
        view.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                reload();
            }
        });

        view.getTxtCariKlasemen().getDocument().addDocumentListener((SimpleDocumentListener) e -> applyKlasemenFilter());
        view.getTxtCariKlasemen().addActionListener(e -> triggerKlasemenSearch());
        view.getBtnCariKlasemen().addActionListener(e -> triggerKlasemenSearch());
        view.getBtnResetKlasemen().addActionListener(e -> resetKlasemenSearch());
        view.getCbFilterTurnamen().addActionListener(e -> {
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
        view.setRefreshEnabled(false);
        view.setStatus("Memuat data kompetisi secara asynchronous (SwingWorker)...", UiTheme.TEXT_MUTED);

        ApiWorker.run(this::fetchAllFromApi,
                snapshot -> {
                    loading = false;
                    sampleMode = false;
                    applySnapshot(snapshot);
                    view.setStatus("● Terhubung ke server (" + ApiClient.getInstance().getBaseUrl() + ")", UiTheme.SUCCESS);
                    view.setRefreshEnabled(true);
                    if (reloadPending) {
                        reloadPending = false;
                        reload();
                    }
                },
                error -> {
                    loading = false;
                    view.setRefreshEnabled(true);
                    System.err.println("[KompetisiController] Gagal memuat data kompetisi dari API: " + error.getMessage());
                    error.printStackTrace();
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
        List<Klasemen> klasemenList = klasemenService.findAll();
        List<PengaturanTurnamen> pengaturanList = pengaturanService.findAll();
        return new KompetisiSnapshot(faseList, matchList, klasemenList, pengaturanList);
    }

    private void applySnapshot(KompetisiSnapshot snapshot) {
        allPengaturanCache.clear();
        allPengaturanCache.addAll(snapshot.pengaturanList());

        allFaseCache.clear();
        allFaseCache.addAll(snapshot.faseList());
        view.setFaseList(allFaseCache);

        allMatchesCache.clear();
        allMatchesCache.addAll(snapshot.matchList());
        applyMatchFilter();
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
        String encoded = URLEncoder.encode(keyword, StandardCharsets.UTF_8);
        klasemenSearchWorker = ApiWorker.run(
                () -> {
                    List<Klasemen> result = ApiClient.getInstance().get(
                            KLASEMEN_ENDPOINT + "?search=" + encoded, KLASEMEN_LIST_TYPE);
                    return result != null ? result : new ArrayList<>();
                },
                serverRows -> {
                    if (!serverRows.isEmpty() && serverRows.size() >= allKlasemenCache.size()) {
                        allKlasemenCache.clear();
                        allKlasemenCache.addAll(serverRows);
                    }
                    applyKlasemenFilterOn(serverRows);
                },
                error -> {
                    System.err.println("[KompetisiController] Pencarian klasemen ke API gagal: " + error.getMessage());
                    error.printStackTrace();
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

        for (Klasemen k : source) {
            int fallbackRank = fallbackRankByFase.merge(k.getIdFase(), 1, Integer::sum);
            int faseRank = trueRankById.getOrDefault(k.getId(), fallbackRank);
            boolean turnamenMatch = filterAllTurnamen
                    || (k.getNamaTurnamen() != null && k.getNamaTurnamen().equalsIgnoreCase(turnamenFilter));
            boolean keywordMatch = keyword.isEmpty() || matchesKlasemenKeyword(k, keyword);

            if (turnamenMatch && keywordMatch) {
                int top = k.getTopLolosPlayoff() > 0 ? k.getTopLolosPlayoff() : 4;
                String keterangan = faseRank <= top
                        ? KompetisiPanel.STATUS_LOLOS_PLAYOFFS
                        : KompetisiPanel.STATUS_ZONA_ELIMINASI;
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
        String faseInfo = resolveActiveFaseInfo(turnamenFilter);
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

    private void applyMatchFilter() {
        String selected = view.getSelectedStatusFilter();
        List<Pertandingan> filtered = new ArrayList<>();
        for (Pertandingan entry : allMatchesCache) {
            if ("SEMUA".equals(selected)
                    || (entry.getStatusMatch() != null && entry.getStatusMatch().equalsIgnoreCase(selected))) {
                filtered.add(entry);
            }
        }
        view.setPertandinganList(filtered);
    }

    private void refreshBracketCards() {
        String turnamenFilter = view.getSelectedTurnamenFilter();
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
            view.showBracketEmpty(subtitle, "Belum ada pertandingan playoffs untuk filter yang dipilih.");
            return;
        }

        Pertandingan ubSf1 = findBracketMatch(playoffMatches, null, "UB-SF1", "SF1", "UPPER BRACKET SF 1");
        Pertandingan ubSf2 = findBracketMatch(playoffMatches, ubSf1, "UB-SF2", "SF2", "UPPER BRACKET SF 2");
        if (ubSf1 == null || ubSf2 == null) {
            Pertandingan exclude = ubSf1 != null ? ubSf1 : ubSf2;
            List<Pertandingan> ubSfs = playoffMatches.stream()
                    .filter(m -> m != exclude)
                    .filter(m -> containsIgnoreCase(m.getKodeMatch(), "UB-SF")
                            || containsIgnoreCase(m.getKodeMatch(), "UBSF")
                            || (containsIgnoreCase(m.getBabak(), "Upper") && containsIgnoreCase(m.getBabak(), "SF")))
                    .toList();
            int idx = 0;
            if (ubSf1 == null && idx < ubSfs.size()) {
                ubSf1 = ubSfs.get(idx++);
            }
            if (ubSf2 == null && idx < ubSfs.size()) {
                ubSf2 = ubSfs.get(idx);
            }
        }
        Pertandingan ubFin = findBracketMatch(playoffMatches, null, "UB-FIN", "UBF", "UPPER BRACKET FINAL");
        Pertandingan lbR1 = findBracketMatch(playoffMatches, null, "LB-R1", "LBR1", "LOWER BRACKET R1");
        Pertandingan lbFin = findBracketMatch(playoffMatches, null, "LB-FIN", "LBF", "LOWER BRACKET FINAL");

        if (ubSf1 == null && ubSf2 == null && ubFin == null && lbR1 == null && !playoffMatches.isEmpty()) {
            ubSf1 = playoffMatches.get(0);
            if (playoffMatches.size() > 1) {
                ubSf2 = playoffMatches.get(1);
            }
            if (playoffMatches.size() > 2) {
                ubFin = playoffMatches.get(2);
            }
        }

        String sf1Winner = resolveWinnerName(ubSf1);
        String sf2Winner = resolveWinnerName(ubSf2);
        String sf1Loser = resolveLoserName(ubSf1);
        String sf2Loser = resolveLoserName(ubSf2);

        PlayoffsBracketPanel.MatchSlot slotUbSf1 = buildSlot(ubSf1, "UB SF 1", "TBD A", "TBD B", bestOf);
        PlayoffsBracketPanel.MatchSlot slotUbSf2 = buildSlot(ubSf2, "UB SF 2", "TBD C", "TBD D", bestOf);
        PlayoffsBracketPanel.MatchSlot slotUbFin = buildSlot(
                ubFin,
                "UB FINAL",
                sf1Winner != null ? sf1Winner : "WINNER UB SF 1",
                sf2Winner != null ? sf2Winner : "WINNER UB SF 2",
                bestOf);
        PlayoffsBracketPanel.MatchSlot slotLbR1 = buildSlot(
                lbR1,
                "LB R1",
                sf1Loser != null ? sf1Loser : "LOSER UB SF 1",
                sf2Loser != null ? sf2Loser : "LOSER UB SF 2",
                bestOf);

        String ubFinLoser = resolveLoserName(ubFin);
        String lbR1Winner = resolveWinnerName(lbR1);
        PlayoffsBracketPanel.MatchSlot slotLbFin = buildSlot(
                lbFin,
                "LB FINAL",
                ubFinLoser != null ? ubFinLoser : "LOSER UB FINAL",
                lbR1Winner != null ? lbR1Winner : "WINNER LB R1",
                bestOf);

        PlayoffsBracketPanel.BracketData bracketData = new PlayoffsBracketPanel.BracketData(
                subtitle, slotUbSf1, slotUbSf2, slotUbFin, slotLbR1, slotLbFin);

        if (!keyword.isEmpty() && !matchesBracketFilter(bracketData, playoffMatches, keyword)) {
            view.showBracketEmpty(subtitle, "Tidak ada pertandingan playoffs yang cocok dengan \"" + view.getKlasemenSearchKeyword() + "\".");
            return;
        }
        view.setBracketData(bracketData);
    }

    private boolean isPlayoffMatch(Pertandingan m) {
        if (m.getKodeMatch() != null && m.getKodeMatch().toUpperCase(Locale.ROOT).startsWith("PO-")) {
            return true;
        }
        if ("KNOCKOUT".equalsIgnoreCase(m.getTipeFase())) {
            return true;
        }
        return containsIgnoreCase(m.getNamaFase(), "playoff")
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

    private static Pertandingan findBracketMatch(List<Pertandingan> matches, Pertandingan exclude,
                                                 String primaryKode, String altKode, String babakToken) {
        for (Pertandingan m : matches) {
            if (m != exclude && (containsIgnoreCase(m.getKodeMatch(), primaryKode)
                    || containsIgnoreCase(m.getKodeMatch(), altKode)
                    || containsIgnoreCase(m.getBabak(), babakToken))) {
                return m;
            }
        }
        return null;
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

    private static String resolveWinnerName(Pertandingan m) {
        if (m == null || !Pertandingan.STATUS_SELESAI.equalsIgnoreCase(m.getStatusMatch())) {
            return null;
        }
        if (m.getSkorA() > m.getSkorB() && !isBlankOrPlaceholder(m.getNamaTimA())) {
            return m.getNamaTimA();
        }
        if (m.getSkorB() > m.getSkorA() && !isBlankOrPlaceholder(m.getNamaTimB())) {
            return m.getNamaTimB();
        }
        if (!isBlankOrPlaceholder(m.getNamaPemenang())) {
            return m.getNamaPemenang();
        }
        return null;
    }

    private static String resolveLoserName(Pertandingan m) {
        if (m == null || !Pertandingan.STATUS_SELESAI.equalsIgnoreCase(m.getStatusMatch())) {
            return null;
        }
        if (m.getSkorA() > m.getSkorB() && !isBlankOrPlaceholder(m.getNamaTimB())) {
            return m.getNamaTimB();
        }
        if (m.getSkorB() > m.getSkorA() && !isBlankOrPlaceholder(m.getNamaTimA())) {
            return m.getNamaTimA();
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

    private void handleUpdateScore() {
        Integer selectedId = view.getSelectedMatchId().orElse(null);
        if (selectedId == null) {
            view.showInfoDialog("Informasi", "Pilih satu pertandingan pada tabel terlebih dahulu.");
            return;
        }
        Pertandingan entry = allMatchesCache.stream()
                .filter(m -> m.getId() == selectedId)
                .findFirst()
                .orElse(null);
        if (entry == null) {
            return;
        }

        view.promptUpdateScore(entry).ifPresent(input -> submitScoreUpdate(entry, input));
    }

    private void submitScoreUpdate(Pertandingan entry, KompetisiPanel.ScoreUpdateInput input) {
        try {
            validateScoreInput(entry, input);
        } catch (ValidationException e) {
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
                    System.err.println("[KompetisiController] Gagal update skor pertandingan #"
                            + entry.getId() + ": " + error.getMessage());
                    error.printStackTrace();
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
        String status = input.statusMatch() != null ? input.statusMatch().trim().toUpperCase() : "";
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
        entry.setSkorA(newA);
        entry.setSkorB(newB);
        entry.setStatusMatch(newStatus);
        if (Pertandingan.STATUS_SELESAI.equals(newStatus)) {
            entry.setNamaPemenang(newA > newB ? entry.getNamaTimA() : (newB > newA ? entry.getNamaTimB() : "-"));
        } else {
            entry.setNamaPemenang("-");
        }
        applyMatchFilter();
        refreshBracketCards();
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

        return new KompetisiSnapshot(fase, matches, klasemen, pengaturan);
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

    private record KompetisiSnapshot(
            List<FaseKompetisi> faseList,
            List<Pertandingan> matchList,
            List<Klasemen> klasemenList,
            List<PengaturanTurnamen> pengaturanList) {
    }
}
