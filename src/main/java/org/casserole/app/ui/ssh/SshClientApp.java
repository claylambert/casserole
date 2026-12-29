/*
 * Copyright (c) 2026 Clay Lambert <the.sovereign.systems.architect@gmail.com>
 * All rights reserved.
 *
 * Author: Clay Lambert
 *
 * Licensed under the MIT License.
 * If you use or modify this source, you must include this copyright notice
 * and the MIT License permission notice in all copies or substantial portions
 * of the software, including modifications.
 */

package org.casserole.app.ui.ssh;

import java.awt.AWTEvent;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.Image;
import java.awt.Insets;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.KeyboardFocusManager;
import java.awt.KeyEventDispatcher;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.AWTEventListener;
import java.awt.event.MouseEvent;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.Transferable;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URL;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.nio.file.Files;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

import java.awt.Container;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.ImageIcon;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.WindowConstants;
import javax.swing.UIManager;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;

import org.yaml.snakeyaml.Yaml;

import org.aetheris.config.AetherisYaml;
import org.casserole.chat.ReasonSpinner;
import org.casserole.llm.GrokCallOptions;
import org.casserole.llm.GrokLlmService;
import org.springframework.ai.chat.prompt.Prompt;
import org.casserole.llm.LlamaCppCallOptions;
import org.casserole.llm.LlamaCppLlmService;
import org.casserole.mood.MoodDesk;
import org.casserole.ssh.shell.ChatShell;
import org.aetheris.lcarsgraph.GraphDesk;
import org.aetheris.lcarsgraph.GraphDoor;
import org.aetheris.lcarsgraph.GraphPane;
import org.aetheris.lcarsgraph.GraphPicture;
import org.aetheris.lcarsgraph.GraphTurn;
import org.aetheris.swing.AetherisFileName;
import org.aetheris.swing.AetherisNotebookPanel;
import org.aetheris.swing.GraphPaletteDialog;
import org.aetheris.swing.AetherisWorker;
import org.aetheris.swing.ThinkPaneManager;
import org.aetheris.swing.ThinkStream;
import org.aetheris.wire.AmwpClientListener;
import org.aetheris.wire.AmwpCodec;
import org.aetheris.wire.AmwpConstants;
import org.aetheris.wire.AmwpFrame;
import org.apache.logging.log4j.core.config.Configurator;
import org.roux.token.HeuristicTokenCounter;
import org.roux.token.StoredCountEstimator;
import org.roux.token.Transcript;

import com.jediterm.core.util.TermSize;

// @aa-sdd PK-1155 docs/specs/common/formal-plan.spec.md
// @aa-sdd PK-1147 docs/specs/common/formal-plan.spec.md
// @aa-sdd PK-1141 docs/specs/common/formal-plan.spec.md
// @aa-sdd PK-1138 docs/specs/common/formal-plan.spec.md
// @aa-sdd PK-1137 docs/specs/common/formal-plan.spec.md
// @aa-sdd PK-1134 docs/specs/common/formal-plan.spec.md
// @aa-sdd PK-1133 docs/specs/common/formal-plan.spec.md
// @aa-sdd PK-1131 docs/specs/common/formal-plan.spec.md
// @aa-sdd PK-1123 docs/specs/common/formal-plan.spec.md
// @aa-sdd PK-1118 docs/specs/common/formal-plan.spec.md
// @aa-sdd PK-1117 docs/specs/common/formal-plan.spec.md
// @aa-sdd PK-1160 docs/specs/common/stages.spec.md
// @aa-sdd PK-1159 docs/specs/common/stages.spec.md
// @aa-sdd PK-1158 docs/specs/common/stages.spec.md
// @aa-sdd PK-1106 docs/specs/common/formal-plan.spec.md
// @aa-sdd PK-1100 docs/specs/common/formal-plan.spec.md
// @aa-sdd PK-1094 docs/specs/common/formal-plan.spec.md
// @aa-sdd PK-1055 docs/specs/common/formal-plan.spec.md
// @aa-sdd PK-1050 docs/specs/common/formal-plan.spec.md
// @aa-sdd PK-1049 docs/specs/common/formal-plan.spec.md
// @aa-sdd PK-1162 docs/specs/common/stages.spec.md
// @aa-sdd PK-1231 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
// @aa-sdd PK-1022 docs/specs/common/formal-plan.spec.md
// @aa-sdd PK-1017 docs/specs/common/formal-plan.spec.md
// @aa-sdd PK-1016 docs/specs/common/formal-plan.spec.md
// @aa-sdd PK-1013 docs/specs/common/formal-plan.spec.md
// @aa-sdd PK-1012 docs/specs/common/formal-plan.spec.md
// @aa-sdd PK-996 docs/specs/common/formal-plan.spec.md
// @aa-sdd PK-1232 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
// @aa-sdd PK-1232 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
/**
 * The {@code SshClientApp} window is the dark SSH client.
 * JediTerm is the terminal widget inside each pane.
 * The frame holds the {@link FoldingPanel}, the {@link SshConnectionPanel}, the {@link TerminalSession} list, and the {@link AetherisNotebookPanel}.
 * Connect and disconnect go through {@link SshSessionController}.
 * The window uses the Metal look from {@link SshClientTheme}.
 *
 *
 * @author clayl (2026-08-24)
 */
// @aa-sdd PK-840 docs/specs/common/stages.spec.md
// @aa-sdd PK-935 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
// @aa-sdd PK-731 docs/specs/common/stages.spec.md
// @aa-sdd PK-175 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
// @aa-sdd PK-732 docs/specs/common/stages.spec.md
// @aa-sdd PK-733 docs/specs/common/stages.spec.md
// @aa-sdd PK-177 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
// @aa-sdd PK-178 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
// @aa-sdd PK-740 docs/specs/common/stages.spec.md
// @aa-sdd PK-741 docs/specs/common/stages.spec.md
// @aa-sdd PK-180 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
// @aa-sdd PK-846 docs/specs/common/stages.spec.md
// @aa-sdd PK-847 docs/specs/common/stages.spec.md
// @aa-sdd PK-848 docs/specs/common/stages.spec.md
// @aa-sdd PK-182 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
// @aa-sdd PK-749 docs/specs/common/stages.spec.md
// @aa-sdd PK-750 docs/specs/common/stages.spec.md
// @aa-sdd PK-755 docs/specs/common/stages.spec.md
// @aa-sdd PK-756 docs/specs/common/stages.spec.md
// @aa-sdd PK-757 docs/specs/common/stages.spec.md
// @aa-sdd PK-783 docs/specs/common/stages.spec.md
// @aa-sdd PK-195 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
// @aa-sdd PK-1121 docs/specs/common/formal-plan.spec.md
// @aa-sdd PK-866 docs/specs/common/stages.spec.md
// @aa-sdd PK-1111 docs/specs/common/formal-plan.spec.md
// @aa-sdd PK-1111 docs/specs/common/formal-plan.spec.md
// @aa-sdd PK-645 docs/specs/common/formal-plan.spec.md
// @aa-sdd PK-1083 docs/specs/common/formal-plan.spec.md
// @aa-sdd PK-651 docs/specs/common/formal-plan.spec.md
// @aa-sdd PK-652 docs/specs/common/formal-plan.spec.md
// @aa-sdd PK-877 docs/specs/common/stages.spec.md
// @aa-sdd PK-653 docs/specs/common/formal-plan.spec.md
// @aa-sdd PK-220 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
// @aa-sdd PK-221 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
// @aa-sdd PK-938 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
// @aa-sdd PK-222 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
// @aa-sdd PK-946 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
// @aa-sdd PK-668 docs/specs/common/formal-plan.spec.md
// @aa-sdd PK-669 docs/specs/common/formal-plan.spec.md
// @aa-sdd PK-689 docs/specs/common/pre-plan.spec.md
// @aa-sdd PK-690 docs/specs/common/pre-plan.spec.md
// @aa-sdd PK-691 docs/specs/common/pre-plan.spec.md
// @aa-sdd PK-692 docs/specs/common/pre-plan.spec.md
// @aa-sdd PK-693 docs/specs/common/pre-plan.spec.md
// @aa-sdd PK-694 docs/specs/common/pre-plan.spec.md
// @aa-sdd PK-1353 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
// @aa-sdd PK-1354 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
// @aa-sdd PK-950 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
// @aa-sdd PK-246 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
// @aa-sdd PK-1360 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
// @aa-sdd PK-1362 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
// @aa-sdd PK-951 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
// @aa-sdd PK-716 docs/specs/common/server.spec.md
// @aa-sdd PK-252 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
// @aa-sdd PK-255 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
// @aa-sdd PK-256 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
// @aa-sdd PK-260 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
// @aa-sdd PK-261 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
// @aa-sdd PK-265 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
// @aa-sdd PK-271 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
// @aa-sdd PK-281 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
// @aa-sdd PK-282 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
// @aa-sdd PK-184 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
// @aa-sdd PK-764 docs/specs/common/stages.spec.md
// @aa-sdd PK-768 docs/specs/common/stages.spec.md
// @aa-sdd PK-770 docs/specs/common/stages.spec.md
// @aa-sdd PK-871 docs/specs/common/stages.spec.md
// @aa-sdd PK-772 docs/specs/common/stages.spec.md
// @aa-sdd PK-938 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
// @aa-sdd PK-775 docs/specs/common/stages.spec.md
// @aa-sdd PK-400 docs/specs/java/org/casserole/log/log.spec.md
// @aa-sdd PK-942 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
// @aa-sdd PK-199 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
// @aa-sdd PK-1133 docs/specs/common/formal-plan.spec.md
// @aa-sdd PK-1131 docs/specs/common/formal-plan.spec.md
// @aa-sdd PK-636 docs/specs/common/formal-plan.spec.md
// @aa-sdd PK-203 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
// @aa-sdd PK-1117 docs/specs/common/formal-plan.spec.md
// @aa-sdd PK-208 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
// @aa-sdd PK-869 docs/specs/common/stages.spec.md
// @aa-sdd PK-210 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
// @aa-sdd PK-1103 docs/specs/common/formal-plan.spec.md
// @aa-sdd PK-870 docs/specs/common/stages.spec.md
// @aa-sdd PK-212 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
// @aa-sdd PK-215 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
// @aa-sdd PK-643 docs/specs/common/formal-plan.spec.md
// @aa-sdd PK-1092 docs/specs/common/formal-plan.spec.md
// @aa-sdd PK-218 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
// @aa-sdd PK-1163 docs/specs/java/org/casserole/edit/edit.spec.md
// @aa-sdd PK-873 docs/specs/common/stages.spec.md
// @aa-sdd PK-945 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
// @aa-sdd PK-1164 docs/specs/java/org/aetheris/swing/swing.spec.md
// @aa-sdd PK-772 docs/specs/common/stages.spec.md
// @aa-sdd PK-650 docs/specs/common/formal-plan.spec.md
// @aa-sdd PK-671 docs/specs/common/formal-plan.spec.md
// @aa-sdd PK-227 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
// @aa-sdd PK-677 docs/specs/common/formal-plan.spec.md
// @aa-sdd PK-679 docs/specs/common/formal-plan.spec.md
// @aa-sdd PK-228 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
// @aa-sdd PK-229 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
// @aa-sdd PK-231 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
// @aa-sdd PK-242 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
public class SshClientApp extends JFrame
    implements SshConnectionPanel.Listener, TerminalSession.Host, AetherisNotebookPanel.Host {

    /**
     * The {@code MAX_PASTE_CHARS} limit is the longest paste this window will send.
     * The value is {@link ConsolePaste#MAX_CHARS}.
     */
    private static final int MAX_PASTE_CHARS = ConsolePaste.MAX_CHARS;
    /**
     * The {@code LARGE_FILE} text is the notice before a large import.
     * The import still runs after the notice.
     * The text is {@code This file is large. The import continues.}
     */
    private static final String LARGE_FILE = "This file is large. The import continues.";

    private final SshClientProperties properties;
    private final SshClientTheme theme;
    private final SshConnectionPanel connectionPanel;
    private final DarkJediTermSettings termSettings;
    private final ArrayList<TerminalSession> sessions;
    private TerminalSession focused;
    private final JPanel terminalHost;
    private final JTabbedPane productTabs;
    private JPanel graphHost;
    private final FoldingPanel foldingPanel;
    private final JLabel statusLabel;
    private final JLabel statusUserLabel;
    /**
     * The {@code composerHeat} bar shows the token estimate on the SSH status row.
     * The notebook keeps a separate token display.
     */
    private ComposerHeatbar composerHeat;
    private JLabel composerWord;
    private OllamaTokenDip composerDip;
    private Timer composerHeatTimer;
    /**
     * The DSL session for one graph login.
     * A load and a later update of that login keep this session.
     * A fresh walk calls begin and clears the hold. Another login keeps its own session.
     */
    private final Map<String, DslSession> graphSessions = new HashMap<String, DslSession>();
    /**
     * The {@code sshEdits} queue counts SSH token edits off the Swing thread.
     * The keyboard path only posts an edit.
     */
    private final SshEditQueue sshEdits = new SshEditQueue();
    /**
     * The {@code sshEditSeq} value is the newest edit number.
     * A result from an older number does not paint.
     */
    private long sshEditSeq;
    /**
     * The {@code linkWord} text is the link word on the status line.
     * It starts as {@code Disconnected}.
     * The Aetheris tab keeps its own status line.
     */
    private String linkWord = "Disconnected";
    private String linkHost = "";
    private String linkPort = "";
    /**
     * The {@code aetherisStatusText} value is the last Aetheris status line.
     * A missing value falls back to the notebook strip.
     */
    private String aetherisStatusText;
    private final Timer resizeSaveTimer;
    private final AetherisYaml aetherisYaml;
    private final AetherisWorker aetherisWorker;
    private final AetherisNotebookPanel aetherisPanel;
    /**
     * The {@code aimedSessions} set records connectors that already have a listener.
     * A later aim does not remove that listener.
     */
    private final HashSet<SshTtyConnector> aimedSessions = new HashSet<SshTtyConnector>();
    /**
     * The connector whose next {@code shell_model_result:} opens Model Config.
     * A result from any other pane paints that pane and leaves the dialog closed.
     */
    private final Object consoleOpenLock = new Object();
    private SshTtyConnector consoleOpenConnector;
    private int aetherisEpoch;
    /**
     * The {@code suppressProductTabWrite} flag blocks a programmatic tab change from storing the product tab.
     */
    private boolean suppressProductTabWrite;
    /**
     * The {@code restoreAetheris} flag asks the next successful connection to select the Aetheris tab.
     */
    private boolean restoreAetheris;
    /**
     * The {@code restoreGraph} flag asks the next successful connection to select the Graph tab.
     * The window stays on SSH until the picture is posted.
     */
    private boolean restoreGraph;
    /**
     * The {@code graphEpoch} count drops a graph load armed before a disconnect.
     * A clear of the graph tab moves the count.
     */
    private int graphEpoch;
    /**
     * The word on the startup graph spinner.
     * The rendering spinner keeps its own word.
     */
    static final String STARTUP_LOAD_WORD = "Loading";
    /**
     * True after the first startup graph read is posted.
     */
    private boolean startupLoadBegun;
    /**
     * True after that pane is on the graph tab.
     */
    private boolean startupPaneReady;
    /**
     * True after that vault read has gone quiet.
     */
    private boolean startupReadReady;
    /**
     * True after the first startup load has finished or was dropped.
     * A later load does not show {@link #STARTUP_LOAD_WORD}.
     */
    private boolean startupLoadSpent;
    /**
     * The millisecond the first startup load began.
     */
    private long startupLoadAt;
    /**
     * The spinner for that first load. Null before the graph tab shows it.
     */
    private ReasonSpinner startupLoading;
    /**
     * The last picture viewport. Exit writes it. A session that never showed the graph does not.
     */
    private int graphViewX;
    private int graphViewY;
    private boolean graphViewKnown;
    /**
     * True after the saved viewport has been handed to the graph pane.
     */
    private boolean graphViewHeld;
    /**
     * The {@code leaving} flag is true after a close has started.
     * A later close does not start a second leave.
     */
    private boolean leaving;

    /**
     * The {@code normalFrame} rectangle is the restored window bounds.
     * A maximized frame does not replace it.
     */
    private Rectangle normalFrame;

    /**
     * The constructor builds the window.
     * A null yaml, or a blank title, uses {@link AetherisYaml#DEFAULT_TITLE}.
     * Any other title is trimmed.
     * A null yaml is replaced with a new {@link AetherisYaml}.
     * The notebook, the first {@link TerminalSession}, and the connection panel are created here.
     *
     * The close operation does nothing until the confirm dialog runs.
     * The SSH tab is enabled.
     * The Aetheris tab starts disabled.
     * The status word starts as {@code est. tokens: 1}.
     * The token timer repeats every 200 milliseconds.
     * The resize timer waits 400 milliseconds and does not repeat.
     * The minimum size is 640 by 480.
     *
     * A saved frame that meets a screen is restored.
     * Any other open uses {@link #seatOpeningFrame}.
     * A saved maximized flag sets both maximize bits.
     * A stored Aetheris product tab sets {@code restoreAetheris}.
     * A stored Graph product tab sets {@code restoreGraph} when Enable Graph is on.
     * The selected tab stays SSH until a connection lands.
     *
     * @param properties The persistence store.
     * @param theme The dark painter.
     * @param yaml The Aetheris settings. A null value is replaced.
     */
    public SshClientApp(SshClientProperties properties, SshClientTheme theme, AetherisYaml yaml) {
        super(yaml == null || yaml.getTitle() == null || yaml.getTitle().trim().length() == 0
                ? AetherisYaml.DEFAULT_TITLE : yaml.getTitle().trim());
        this.properties = properties;
        this.theme = theme;
        this.aetherisYaml = yaml == null ? new AetherisYaml() : yaml;
        this.aetherisWorker = new AetherisWorker();
        this.aetherisPanel = new AetherisNotebookPanel(theme, aetherisWorker, this.aetherisYaml, this,
                properties.getFontSize());
        GraphDesk.seatRed(new Consumer<String>() {
            /**
             * The method shows one unhandled graph failure on the red slide.
             * A missing notebook returns.
             *
             * @param text The text is the failure line.
             */
            @Override
            public void accept(String text) {
                if (aetherisPanel != null) {
                    aetherisPanel.graphRed(text);
                }
            }
        });
        this.termSettings = new DarkJediTermSettings(properties);
        this.sessions = new ArrayList<TerminalSession>();
        this.connectionPanel = new SshConnectionPanel(properties, theme, this);
        this.focused = new TerminalSession(termSettings, theme, this);
        this.sessions.add(this.focused);
        wireConsoleImport(this.focused);
        this.terminalHost = new JPanel(new BorderLayout());
        theme.applyPanel(this.terminalHost);
        this.terminalHost.add(this.focused.getPanel(), BorderLayout.CENTER);

        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        setBackground(theme.getFrameBackground());
        getContentPane().setBackground(theme.getFrameBackground());
        setLayout(new BorderLayout());

        productTabs = new JTabbedPane();
        productTabs.addTab("SSH", terminalHost);
        productTabs.addTab("Aetheris", aetherisPanel);
        graphHost = new JPanel(new BorderLayout());
        theme.applyPanel(graphHost);
        productTabs.addTab("Graph", graphHost);
        productTabs.setEnabledAt(1, false);
        productTabs.setEnabledAt(2, properties.isGraphEnabled());
        /**
         * The listener stores the product tab and repaints the status.
         * A suppressed write skips the store and clears nothing.
         * Any other change clears {@code restoreAetheris} and {@code restoreGraph}.
         * Index {@code 1} stores the Aetheris product tab.
         * Index {@code 2} stores the Graph product tab.
         * Index {@code 2} arms this login's graph load.
         * The load does not run on this turn.
         * An empty canvas is checked then. This seat does not ask.
         * Any other index stores the SSH product tab.
         * {@link FoldingPanel#syncPlates} runs when the folding panel exists.
         */
        productTabs.addChangeListener(new ChangeListener() {
            // @aa-sdd PK-1055 docs/specs/common/formal-plan.spec.md
            // @aa-sdd PK-1231 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
            // @aa-sdd PK-1017 docs/specs/common/formal-plan.spec.md
            @Override
            public void stateChanged(ChangeEvent e) {
                if (!suppressProductTabWrite) {
                    restoreAetheris = false;
                    restoreGraph = false;
                    properties.queueProductTab(productWord(productTabs.getSelectedIndex()));
                }
                paintFrameStatus();
                if (foldingPanel != null) {
                    foldingPanel.syncPlates();
                }
                showStartupLoad();
                if (!suppressProductTabWrite && productTabs.getSelectedIndex() == 2) {
                    armGraphLoad();
                }
            }
        });
        /**
         * The listener clears a pending Aetheris restore when SSH is pressed.
         * A suppressed write returns immediately.
         * A false restore flag returns immediately.
         * A press that is not on tab {@code 0} returns immediately.
         * The restore flag is cleared.
         * The stored product tab becomes SSH.
         */
        productTabs.addMouseListener(new MouseAdapter() {
            // @aa-sdd PK-1055 docs/specs/common/formal-plan.spec.md
            // @aa-sdd PK-1231 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
            @Override
            public void mousePressed(MouseEvent e) {
                if (suppressProductTabWrite || (!restoreAetheris && !restoreGraph)) {
                    return;
                }
                int index = productTabs.indexAtLocation(e.getX(), e.getY());
                if (index != 0) {
                    return;
                }
                restoreAetheris = false;
                restoreGraph = false;
                properties.queueProductTab(SshClientProperties.PRODUCT_TAB_SSH);
            }
        });
        /**
         * The picker selects a product tab from the folded row.
         * A suppressed write returns immediately.
         * Index {@code 0} during a pending restore stores the SSH product tab and clears the flag.
         * An index below zero returns immediately.
         * An index past the last tab returns immediately.
         * A disabled tab returns immediately.
         * The already selected index returns immediately.
         * Any other index is selected.
         */
        foldingPanel = new FoldingPanel(connectionPanel, productTabs, theme, new FoldingPanel.BarPick() {
            // @aa-sdd PK-1017 docs/specs/common/formal-plan.spec.md
            @Override
            public void pressed(int index) {
                if (suppressProductTabWrite) {
                    return;
                }
                if (index == 0 && (restoreAetheris || restoreGraph)) {
                    restoreAetheris = false;
                    restoreGraph = false;
                    properties.queueProductTab(SshClientProperties.PRODUCT_TAB_SSH);
                }
                if (index < 0 || productTabs.getTabCount() <= index) {
                    return;
                }
                if (!productTabs.isEnabledAt(index)) {
                    return;
                }
                if (productTabs.getSelectedIndex() == index) {
                    return;
                }
                productTabs.setSelectedIndex(index);
            }
        });
        add(foldingPanel, BorderLayout.CENTER);
        installMenu();
        // @aa-sdd PK-1099 docs/specs/common/formal-plan.spec.md
        foldingPanel.seatCanvas(aetherisPanel.thinkCluster());
        seatFocusedThink();

        statusLabel = new JLabel();
        statusUserLabel = new JLabel("");
        JPanel statusBar = new JPanel(new BorderLayout());
        statusBar.setBackground(theme.getStatusBackground());
        statusBar.setBorder(BorderFactory.createEmptyBorder(3, 8, 3, 8));
        statusLabel.setForeground(theme.getStatusForeground());
        statusLabel.setBackground(theme.getStatusBackground());
        statusUserLabel.setForeground(theme.getStatusForeground());
        statusUserLabel.setBackground(theme.getStatusBackground());
        statusBar.add(statusLabel, BorderLayout.WEST);
        statusBar.add(statusUserLabel, BorderLayout.EAST);
        JPanel statusColumn = new JPanel(new BorderLayout());
        statusColumn.setBackground(theme.getStatusBackground());
        JPanel heatRow = new JPanel(new BorderLayout());
        heatRow.setBackground(theme.getStatusBackground());
        heatRow.setBorder(BorderFactory.createEmptyBorder(2, 8, 0, 8));
        composerHeat = new ComposerHeatbar();
        composerWord = new JLabel("est. tokens: 1");
        composerWord.setForeground(ComposerHeatbar.GREEN);
        heatRow.add(composerHeat, BorderLayout.CENTER);
        heatRow.add(composerWord, BorderLayout.EAST);
        statusColumn.add(heatRow, BorderLayout.NORTH);
        statusColumn.add(statusBar, BorderLayout.CENTER);
        add(statusColumn, BorderLayout.SOUTH);
        /**
         * The callback repaints the token word after a count settles.
         * The settled count is not written into the word.
         * {@link #feedComposerHeat} paints the stored integer.
         */
        composerDip = new OllamaTokenDip(new OllamaTokenDip.Seat() {
            // @aa-sdd PK-1118 docs/specs/common/formal-plan.spec.md
            // @aa-sdd PK-1231 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
            @Override
            public void settled(int count) {
                // The word stays the ring tally. A settled host count does not replace it.
                feedComposerHeat();
            }
        });
        /**
         * The timer posts an SSH edit and repaints the token bar.
         * An Aetheris tab skips the edit.
         * A missing focused session skips the edit.
         * {@link #feedComposerHeat} runs on every tick.
         */
        composerHeatTimer = new Timer(200, new ActionListener() {
            // @aa-sdd PK-1118 docs/specs/common/formal-plan.spec.md
            // @aa-sdd PK-1113 docs/specs/common/formal-plan.spec.md
            // @aa-sdd PK-1017 docs/specs/common/formal-plan.spec.md
            @Override
            public void actionPerformed(ActionEvent event) {
                // The tick paints the stored integer. It does not count.
                // @aa-sdd PK-1088 docs/specs/common/formal-plan.spec.md
                if (productTabs != null
                        && ToolsThinking.front(productTabs.getSelectedIndex()) != ToolsThinking.Plate.AETHERIS
                        && focused != null) {
                    offerSshEdit(focused);
                }
                feedComposerHeat();
            }
        });
        composerHeatTimer.start();

        setStatusDisconnected();

        setMinimumSize(new Dimension(640, 480));
        Rectangle placed = properties.getFrameBounds();
        if (frameOnScreen(placed)) {
            setBounds(placed);
        } else {
            seatOpeningFrame();
        }
        normalFrame = new Rectangle(getBounds());
        if (properties.isFrameMaximized()) {
            setExtendedState(getExtendedState() | JFrame.MAXIMIZED_BOTH);
        }

        /**
         * The timer saves the frame after a resize or a move.
         * {@link #saveFrameState} does the write.
         */
        resizeSaveTimer = new Timer(400, new ActionListener() {
            // @aa-sdd PK-1012 docs/specs/common/formal-plan.spec.md
            // @aa-sdd PK-1233 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
            @Override
            public void actionPerformed(ActionEvent e) {
                saveFrameState();
            }
        });
        resizeSaveTimer.setRepeats(false);

        /**
         * The listener restarts the save timer when the frame changes.
         * A resize also reports the new width and height to {@link FoldingPanel#noteSpan}.
         * A move only restarts the timer.
         */
        addComponentListener(new ComponentAdapter() {
            // @aa-sdd PK-1055 docs/specs/common/formal-plan.spec.md
            // @aa-sdd PK-1012 docs/specs/common/formal-plan.spec.md
            // @aa-sdd PK-1234 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
            @Override
            public void componentResized(ComponentEvent e) {
                resizeSaveTimer.restart();
                foldingPanel.noteSpan(getWidth(), getHeight());
            }

            @Override
            public void componentMoved(ComponentEvent e) {
                resizeSaveTimer.restart();
            }
        });

        /**
         * The listener confirms an exit and paints the caption when the window opens.
         * A closing event calls {@link #confirmAndExit}.
         * A failure of that call still leaves.
         * An opened event calls {@link #paintCaption}.
         * The same event posts {@link #syncShownFont} so the first paint uses the open window.
         */
        addWindowListener(new WindowAdapter() {
            // @aa-sdd PK-1056 docs/specs/common/formal-plan.spec.md
            // @aa-sdd PK-1235 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
            @Override
            public void windowClosing(WindowEvent e) {
                try {
                    confirmAndExit();
                } catch (Throwable ex) {
                    beginLeave();
                }
            }

            @Override
            public void windowOpened(WindowEvent e) {
                paintCaption();
                SwingUtilities.invokeLater(new Runnable() {
                    /**
                     * The method applies the stored font after the window is open.
                     * It calls {@link #syncShownFont} and returns.
                     * It does not paint the caption.
                     * It does not change the selected tab.
                     */
                    @Override
                    public void run() {
                        syncShownFont();
                    }
                });
            }
        });
        /**
         * The listener restarts the save timer when the window state changes.
         * {@link #paintCaption} runs after that restart.
         */
        addWindowStateListener(new WindowAdapter() {
            // @aa-sdd PK-1231 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
            @Override
            public void windowStateChanged(WindowEvent e) {
                resizeSaveTimer.restart();
                paintCaption();
            }
        });
        applyWindowIcon();
        installPasteInterceptor();
        installPaneClickTracker();
        selectSession(this.focused);
        ProductOpen opened = openProductTab(properties.getProductTab(), properties.isGraphEnabled());
        restoreAetheris = opened.restoreAetheris;
        restoreGraph = opened.restoreGraph;
    }

    /**
     * The {@code printConsoleBanner} method prints the console banner.
     * The text comes from the resource {@code /aetheris-banner.txt}.
     * A missing resource returns immediately.
     * The bytes are printed as UTF-8.
     * A read failure leaves the window able to open.
     * The stream is closed afterward.
     *
     */
    private static void printConsoleBanner() {
        InputStream in = SshClientApp.class.getResourceAsStream("/aetheris-banner.txt");
        if (in == null) {
            return;
        }
        try {
            ByteArrayOutputStream raw = new ByteArrayOutputStream();
            byte[] chunk = new byte[1024];
            int n;
            while ((n = in.read(chunk)) >= 0) {
                if (n == 0) {
                    break;
                }
                raw.write(chunk, 0, n);
            }
            System.out.println(new String(raw.toByteArray(), StandardCharsets.UTF_8));
        } catch (IOException ignored) {
            // the window still opens
        } finally {
            try {
                in.close();
            } catch (IOException ignored) {
                // close
            }
        }
    }

    /**
     * The {@code main} method starts the window.
     * {@link #printConsoleBanner} runs first.
     * Log4j is initialized from {@code classpath:log4j2-shell.properties}.
     * A runtime failure from that initialize is ignored.
     * {@link AetherisYaml#ensureHomeFile} writes the home file when it is absent.
     * {@link AetherisYaml#load} reads the arguments.
     * {@link SshClientProperties#load} reads the client file.
     * {@link SshClientProperties#saveIfFileMissing} writes a missing file.
     * The theme defaults are installed before the window is created.
     * The window is created and shown on the Swing thread.
     *
     * @param args The program arguments. {@link AetherisYaml#load} reads them.
     */
    public static void main(String[] args) {
        printConsoleBanner();
        try {
            Configurator.initialize(null, "classpath:log4j2-shell.properties");
        } catch (RuntimeException ignored) {
        }
        AetherisYaml.ensureHomeFile();
        final AetherisYaml yaml = AetherisYaml.load(args);
        SshClientProperties properties = SshClientProperties.load();
        properties.saveIfFileMissing();
        final SshClientTheme theme = new SshClientTheme(properties);
        theme.installLookAndFeelDefaults();
        final SshClientProperties props = properties;
        /**
         * The runnable creates the window and shows it.
         * The properties, the theme, and the yaml from {@code main} are used.
         */
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                SshClientApp app = new SshClientApp(props, theme, yaml);
                app.setVisible(true);
            }
        });
    }

    /**
     * The {@code connectRequested} method connects the focused pane.
     * A live username that already matches the form returns immediately.
     * An empty live name does not take that shortcut.
     * The form is stored as the last request.
     * A connected pane reconnects.
     * Any other state starts a connect.
     */
    @Override
    public void connectRequested() {
        TerminalSession session = requireFocused();
        SshSessionController.ConnectRequest request = buildConnectRequest(session);
        String live = liveUserName(session);
        if (live.length() > 0 && live.equals(request.getUsername())) {
            return;
        }
        session.setLastRequest(request);
        if (session.getState() == SshConnectionState.CONNECTED) {
            session.getController().reconnect(request);
            return;
        }
        session.getController().armDoorSave(new Runnable() {
            /**
             * The {@code run} method saves the client file when a connect is armed.
             * A null properties store returns and does not write a file.
             * Any other call saves the properties.
             * The connect is not started here.
             * The focused pane is not changed.
             */
            @Override
            public void run() {
                if (properties != null) {
                    properties.save();
                }
            }
        });
        session.getController().connect(request);
    }

    /**
     * The {@code usernameChosen} method opens the connection fields.
     * A missing folding panel returns immediately.
     * {@link FoldingPanel#showFields} opens the bar.
     *
     */
    @Override
    public void usernameChosen() {
        if (foldingPanel == null) {
            return;
        }
        foldingPanel.showFields();
    }

    /**
     * The method stores Enable Graph and opens or greys the graph tab.
     * A null properties store, or a null tab pane, returns before the flag is written.
     * The flag is stored.
     * Off selects SSH when Graph is the selected tab, then stops a walk in flight.
     * That select suppresses the product-tab listener, stores the SSH word, and clears the Graph return.
     * Off while another tab is selected clears the Graph return and leaves the selected tab.
     * On, when the Graph return is armed or the stored word is Graph, arms the Graph return if Graph is not already selected.
     * A turn on that is already showing Graph leaves the selected tab.
     * The client file is saved.
     * When the Graph tab exists, it is enabled or disabled to match the flag.
     * Off stops the walk for the live login and returns.
     * That stop does not arm a load.
     * On arms a saved graph load. This path does not ask.
     * The load does not run on this turn.
     *
     * @param on The flag is true when the graph tab is open.
     */
    @Override
    public void graphEnabled(boolean on) {
        if (properties == null || productTabs == null) {
            return;
        }
        properties.setGraphEnabled(on);
        if (!on && productTabs.getTabCount() > 2 && productTabs.getSelectedIndex() == 2) {
            suppressProductTabWrite = true;
            productTabs.setSelectedIndex(0);
            suppressProductTabWrite = false;
            properties.setProductTab(SshClientProperties.PRODUCT_TAB_SSH);
            restoreGraph = false;
        } else if (!on) {
            restoreGraph = false;
        } else if (restoreGraph || SshClientProperties.PRODUCT_TAB_GRAPH.equals(properties.getProductTab())) {
            if (productTabs.getSelectedIndex() != 2) {
                restoreGraph = true;
            }
        }
        properties.save();
        if (productTabs.getTabCount() > 2) {
            productTabs.setEnabledAt(2, on);
        }
        if (!on) {
            GraphDesk.halt(liveUserName(focused));
            return;
        }
        armGraphLoad();
    }

    /**
     * The {@code liveUserName} method returns the username on a live link.
     * A null session returns an empty string.
     * A session that is not connected returns an empty string.
     * A missing connector returns an empty string.
     * A connector that is not connected returns an empty string.
     * A missing last request, or a null username, returns an empty string.
     *
     * @param session The focused pane.
     * @return The username, or an empty string.
     */
    private String liveUserName(TerminalSession session) {
        if (session == null || session.getState() != SshConnectionState.CONNECTED) {
            return "";
        }
        SshTtyConnector connector = session.getLiveConnector();
        if (connector == null || !connector.isConnected()) {
            return "";
        }
        SshSessionController.ConnectRequest last = session.getLastRequest();
        if (last == null || last.getUsername() == null) {
            return "";
        }
        return last.getUsername();
    }

    /**
     * The {@code disconnectRequested} method disconnects the focused pane.
     */
    @Override
    public void disconnectRequested() {
        requireFocused().getController().disconnect();
    }

    /**
     * The {@code reconnectRequested} method reconnects the focused pane.
     * The form is stored as the last request.
     * The controller then reconnects.
     */
    @Override
    public void reconnectRequested() {
        TerminalSession session = requireFocused();
        SshSessionController.ConnectRequest request = buildConnectRequest(session);
        session.setLastRequest(request);
        session.getController().reconnect(request);
    }

    /**
     * The method applies the stored font once the window can report its size.
     * The first measure runs before the window is open.
     * A font change already measures again, and the full word shows.
     * This call is that same measure.
     * A missing connection bar returns immediately.
     * That return leaves the open panes at their current size.
     * Any other call reads the bar size and calls {@link #fontSizeChanged}.
     */
    private void syncShownFont() {
        if (connectionPanel == null) {
            return;
        }
        fontSizeChanged(connectionPanel.getFontSize());
    }

    /**
     * The {@code fontSizeChanged} method applies one font size.
     * The connection bar, the menu, every terminal pane, the notebook, and the open graph all receive it.
     *
     * @param fontSize The size from the font control, in points.
     */
    @Override
    public void fontSizeChanged(int fontSize) {
        connectionPanel.applyBarFont(fontSize);
        foldingPanel.applyMenuFont(fontSize);
        for (int i = 0; i < sessions.size(); i++) {
            sessions.get(i).getPanel().setFontSize(fontSize);
        }
        aetherisPanel.setUiFontSize(fontSize);
        seatGraphType(fontSize);
    }

    /**
     * The method seats the master size on the open graph.
     * A missing host returns.
     * A graph that is not on the tab waits until the canvas is seated.
     * The first child is changed only when it is a graph pane.
     * Any other child is left in place.
     *
     * @param fontSize The size from the font control, in points.
     */
    private void seatGraphType(int fontSize) {
        if (graphHost == null || graphHost.getComponentCount() == 0) {
            return;
        }
        Component child = graphHost.getComponent(0);
        if (child instanceof GraphPane) {
            ((GraphPane) child).typeSize(fontSize);
        }
    }

    /**
     * The {@code modeChangeRequested} method stores the mode and may reconnect.
     * A connected pane reconnects with the current form.
     * A connecting pane reconnects with the current form.
     * Any other state does not reconnect.
     * The status line is repainted.
     *
     * @param mode The mode now selected on the bar. The form read includes it.
     */
    @Override
    public void modeChangeRequested(SshSessionMode mode) {
        TerminalSession session = requireFocused();
        if (session.getState() == SshConnectionState.CONNECTED
            || session.getState() == SshConnectionState.CONNECTING) {
            SshSessionController.ConnectRequest request = buildConnectRequest(session);
            session.setLastRequest(request);
            session.getController().reconnect(request);
        }
        paintFrameStatus();
    }

    /**
     * The {@code clearTerminalRequested} method clears the focused terminal.
     * Focus returns to that terminal.
     */
    @Override
    public void clearTerminalRequested() {
        TerminalSession session = requireFocused();
        session.getPanel().clearTerminal();
        session.getPanel().requestTerminalFocus();
    }

    /**
     * The {@code newTermRequested} method opens the split dialog.
     * {@link #promptAndSplit} asks horizontal or vertical.
     */
    @Override
    public void newTermRequested() {
        promptAndSplit();
    }

    /**
     * The {@code closePaneRequested} method closes the focused pane.
     * {@link #closeFocusedPane} keeps the last pane.
     */
    @Override
    public void closePaneRequested() {
        closeFocusedPane();
    }

    /**
     * The {@code sendFileRequested} method loads a file into the paste editor.
     * A cancelled dialog returns immediately.
     * The read runs on a daemon thread named {@code ssh-send-file}.
     */
    @Override
    public void sendFileRequested() {
        final File file = chooseRememberedFile(this);
        if (file == null) {
            return;
        }
        /**
         * The runnable reads the chosen file as a paste.
         * {@link #sendFileAsPaste} opens the editor.
         */
        Thread worker = new Thread(new Runnable() {
            @Override
            public void run() {
                sendFileAsPaste(file);
            }
        }, "ssh-send-file");
        worker.setDaemon(true);
        worker.start();
    }

    /**
     * The {@code wireConsoleImport} method connects one pane to import, model, transfer, and draft callbacks.
     * The import callback calls {@link #importIntoSession}.
     * The model callback selects the pane and asks the notebook for the console model.
     * The transfer callback selects the pane and transfers from the console.
     * The draft callback posts an SSH edit.
     * An edit is also posted once when the wiring finishes.
     *
     * @param session The pane that owns the callbacks.
     */
    private void wireConsoleImport(final TerminalSession session) {
        /**
         * The runnable imports a file into this pane.
         */
        session.getPanel().setImportRequest(new Runnable() {
            // @aa-sdd PK-1016 docs/specs/common/formal-plan.spec.md
            // @aa-sdd PK-1236 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
            @Override
            public void run() {
                importIntoSession(session);
            }
        });
        /**
         * The runnable selects this pane.
         * The notebook is asked for the console model.
         */
        session.getPanel().setSelectModelRequest(new Runnable() {
            // @aa-sdd PK-1016 docs/specs/common/formal-plan.spec.md
            @Override
            public void run() {
                selectSession(session);
                aetherisPanel.requestConsoleModel();
            }
        });
        /**
         * The runnable selects this pane.
         * The notebook transfers from the console.
         */
        session.getPanel().setTransferRequest(new Runnable() {
            // @aa-sdd PK-1016 docs/specs/common/formal-plan.spec.md
            // @aa-sdd PK-1237 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
            @Override
            public void run() {
                selectSession(session);
                aetherisPanel.transferFromConsole();
            }
        });
        /**
         * The runnable posts an SSH edit for this pane.
         * The count is not computed on this call.
         */
        session.getPanel().setDraftBeat(new Runnable() {
            // @aa-sdd PK-1104 docs/specs/common/formal-plan.spec.md
            // @aa-sdd PK-1103 docs/specs/common/formal-plan.spec.md
            // @aa-sdd PK-1102 docs/specs/common/formal-plan.spec.md
            @Override
            public void run() {
                // The key wrote the line. This posts. The count is not on this call.
                // @aa-sdd PK-1088 docs/specs/common/formal-plan.spec.md
                offerSshEdit(session);
            }
        });
        offerSshEdit(session);
    }

    /**
     * The {@code importIntoSession} method inserts a file at the console cursor.
     * A null session returns immediately.
     * The pane is selected.
     * A pane that is not connected shows {@code Not connected.} and returns.
     * A cancelled file dialog returns immediately.
     * The read runs on a daemon thread named {@code ssh-import}.
     *
     * @param session The pane that receives the file.
     */
    private void importIntoSession(final TerminalSession session) {
        if (session == null) {
            return;
        }
        selectSession(session);
        if (session.getState() != SshConnectionState.CONNECTED) {
            showNotice("Import", "Not connected.");
            return;
        }
        final File file = chooseRememberedFile(this);
        if (file == null) {
            return;
        }
        /**
         * The runnable reads the import file off the Swing thread.
         * A file longer than {@link #MAX_PASTE_CHARS} shows {@link #LARGE_FILE} first.
         * A refusal of that notice stops the import.
         * A length check that throws shows the notice and stops.
         * A null read stops.
         * The paste is sent later on the Swing thread.
         */
        Thread worker = new Thread(new Runnable() {
            // @aa-sdd PK-1238 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
            @Override
            public void run() {
                boolean large = false;
                try {
                    large = file.length() > MAX_PASTE_CHARS;
                } catch (Throwable ex) {
                    showNotice("Import", noticeMessage(ex));
                    return;
                }
                if (large) {
                    if (!showPolite("Import", LARGE_FILE)) {
                        return;
                    }
                }
                final String text = readImportStream(file, "Import");
                if (text == null) {
                    return;
                }
                /**
                 * The runnable sends the imported text as a paste.
                 * Focus returns to the terminal.
                 * A failure shows a notice titled {@code Import}.
                 */
                SwingUtilities.invokeLater(new Runnable() {
                    // @aa-sdd PK-1239 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
                    @Override
                    public void run() {
                        try {
                            session.getController().sendPaste(text);
                            session.getPanel().requestTerminalFocus();
                        } catch (Throwable ex) {
                            showNotice("Import", noticeMessage(ex));
                        }
                    }
                });
            }
        }, "ssh-import");
        worker.setDaemon(true);
        worker.start();
    }

    /**
     * The {@code sendFileAsPaste} method reads a file and opens the paste editor.
     * A refused read returns immediately.
     * The editor does not submit the text by itself.
     *
     * @param file The chosen file.
     */
    private void sendFileAsPaste(File file) {
        String text = readConsoleText(file, "Load File");
        if (text == null) {
            return;
        }
        openPasteDialog(text);
    }

    /**
     * The {@code readImportStream} method reads an import file in chunks.
     * The chunk size is 8192 bytes.
     * The first 4096 bytes are kept as a sample.
     * A sample that looks binary shows {@code File looks binary. Send a UTF-8 text file.} and returns null.
     * The bytes are decoded as UTF-8.
     * Newlines are normalized.
     * An empty text shows {@code File is empty.} and returns null.
     * A file longer than {@link #MAX_PASTE_CHARS} is still returned.
     * A thrown failure shows the notice and returns null.
     * The stream is closed.
     *
     * @param file The chosen file.
     * @param title The dialog title when the file is refused.
     * @return The normalized text, or null when the caller should stop.
     */
    private String readImportStream(File file, String title) {
        InputStream in = null;
        try {
            in = new BufferedInputStream(new FileInputStream(file));
            ByteArrayOutputStream raw = new ByteArrayOutputStream();
            byte[] chunk = new byte[8192];
            byte[] sample = new byte[4096];
            int filled = 0;
            int n;
            while ((n = in.read(chunk)) >= 0) {
                if (n == 0) {
                    break;
                }
                if (filled < sample.length) {
                    int take = Math.min(sample.length - filled, n);
                    System.arraycopy(chunk, 0, sample, filled, take);
                    filled += take;
                }
                raw.write(chunk, 0, n);
            }
            byte[] head = new byte[filled];
            if (filled > 0) {
                System.arraycopy(sample, 0, head, 0, filled);
            }
            if (looksBinary(head)) {
                showNotice(title, "File looks binary. Send a UTF-8 text file.");
                return null;
            }
            String text = new String(raw.toByteArray(), StandardCharsets.UTF_8);
            text = normalizeNewlines(text);
            if (text.length() == 0) {
                showNotice(title, "File is empty.");
                return null;
            }
            return text;
        } catch (Throwable ex) {
            showNotice(title, noticeMessage(ex));
            return null;
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (IOException ignored) {
                    // close
                }
            }
        }
    }

    /**
     * The {@code showPolite} method shows an information dialog before a large import.
     * On the Swing thread the dialog runs immediately.
     * Off that thread the call waits until the dialog returns.
     * A failure shows an error notice and returns false.
     * The return is true only after the dialog has been shown.
     *
     * @param title The dialog title.
     * @param message The notice text.
     * @return True when the dialog was shown.
     */
    private boolean showPolite(final String title, final String message) {
        final boolean[] shown = new boolean[1];
        /**
         * The runnable shows the information dialog.
         * The shown flag becomes true after the dialog returns.
         */
        Runnable show = new Runnable() {
            // @aa-sdd PK-1016 docs/specs/common/formal-plan.spec.md
            @Override
            public void run() {
                JOptionPane.showMessageDialog(
                        SshClientApp.this,
                        message,
                        title,
                        JOptionPane.INFORMATION_MESSAGE);
                shown[0] = true;
            }
        };
        try {
            if (SwingUtilities.isEventDispatchThread()) {
                show.run();
            } else {
                SwingUtilities.invokeAndWait(show);
            }
        } catch (Throwable ex) {
            showNotice(title, noticeMessage(ex));
            return false;
        }
        return shown[0];
    }

    /**
     * The {@code readConsoleText} method reads a whole file for Load File.
     * A binary sample shows {@code File looks binary. Send a UTF-8 text file.} and returns null.
     * The bytes are decoded as UTF-8 and the newlines are normalized.
     * An empty text shows {@code File is empty.} and returns null.
     * A text longer than {@link #MAX_PASTE_CHARS} shows the limit and returns null.
     * A thrown failure shows the notice and returns null.
     *
     * @param file The chosen file.
     * @param title The dialog title when the file is refused.
     * @return The normalized text, or null when the caller should stop.
     */
    private String readConsoleText(File file, String title) {
        try {
            byte[] raw = Files.readAllBytes(file.toPath());
            if (looksBinary(raw)) {
                showNotice(title, "File looks binary. Send a UTF-8 text file.");
                return null;
            }
            String text = new String(raw, StandardCharsets.UTF_8);
            text = normalizeNewlines(text);
            if (text.length() == 0) {
                showNotice(title, "File is empty.");
                return null;
            }
            if (text.length() > MAX_PASTE_CHARS) {
                showNotice(title, "File exceeds " + MAX_PASTE_CHARS + " characters.");
                return null;
            }
            return text;
        } catch (Exception ex) {
            showNotice(title, noticeMessage(ex));
            return null;
        }
    }

    /**
     * The {@code noticeMessage} method chooses a short failure line.
     * A null message uses the simple class name.
     * An empty message uses the simple class name.
     * Any other message is returned as it is.
     *
     * @param ex The failure.
     * @return The line shown in the dialog.
     */
    private String noticeMessage(Throwable ex) {
        String message = ex.getMessage();
        if (message == null || message.length() == 0) {
            return ex.getClass().getSimpleName();
        }
        return message;
    }

    /**
     * The {@code looksBinary} method rejects a sample that should not be pasted.
     * A null array returns false.
     * An empty array returns false.
     * The sample is at most 4096 bytes.
     * A zero byte returns true.
     * A byte below 9 counts as a control.
     * A byte above 13 and below 32 counts as a control.
     * The sample is binary when the control count times ten is greater than the sample length.
     *
     * @param raw The file bytes.
     * @return True when the file should not be pasted.
     */
    private boolean looksBinary(byte[] raw) {
        if (raw == null || raw.length == 0) {
            return false;
        }
        int control = 0;
        int sample = raw.length < 4096 ? raw.length : 4096;
        for (int i = 0; i < sample; i++) {
            int b = raw[i] & 0xFF;
            if (b == 0) {
                return true;
            }
            if (b < 9 || (b > 13 && b < 32)) {
                control++;
            }
        }
        return control * 10 > sample;
    }

    /**
     * The {@code normalizeNewlines} method normalizes newlines for a paste.
     * {@link ConsolePaste#normalize} does the work.
     *
     * @param text The file text.
     * @return The normalized text.
     */
    private String normalizeNewlines(String text) {
        return ConsolePaste.normalize(text);
    }

    /**
     * The {@code applyWindowIcon} method sets the frame icons.
     * The first resource is {@code /icons/aetheris.jpg}.
     * A missing file tries {@code /icons/casserole.jpg}.
     * A missing second file returns immediately.
     * The image list holds the master, a 32-pixel copy, and a 16-pixel copy.
     *
     */
    private void applyWindowIcon() {
        URL url = SshClientApp.class.getResource("/icons/aetheris.jpg");
        if (url == null) {
            url = SshClientApp.class.getResource("/icons/casserole.jpg");
        }
        if (url == null) {
            return;
        }
        Image master = Toolkit.getDefaultToolkit().getImage(url);
        ArrayList<Image> icons = new ArrayList<Image>();
        icons.add(master);
        icons.add(master.getScaledInstance(32, 32, Image.SCALE_SMOOTH));
        icons.add(master.getScaledInstance(16, 16, Image.SCALE_SMOOTH));
        setIconImages(icons);
    }

    /**
     * The {@code installPasteInterceptor} method installs one keyboard dispatcher.
     * Ctrl+V and Ctrl+Shift+V open the paste editor.
     * Ctrl+Shift+D splits side by side.
     * Ctrl+Shift+E splits one above the other.
     * Ctrl+Shift+W closes the focused pane.
     */
    private void installPasteInterceptor() {
        /**
         * The dispatcher handles terminal chords on key press.
         * Any other event id returns false.
         * Ctrl+Shift+D consumes the event and splits side by side.
         * Ctrl+Shift+E consumes the event and splits vertically.
         * Ctrl+Shift+W consumes the event and closes the focused pane.
         *
         * A copy chord with the terminal focused copies the highlight and returns true.
         * A copy chord without terminal focus returns false.
         * Ctrl+Z without Alt, and with the terminal focused, writes the undo byte.
         * Ctrl+Shift+Z without Alt writes the redo bytes.
         * That undo chord without terminal focus returns false.
         *
         * A press that is not Ctrl+V returns false.
         * Ctrl+V without terminal focus returns false.
         * Ctrl+V with terminal focus opens the paste editor and returns true.
         */
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(new KeyEventDispatcher() {
            // @aa-sdd PK-1163 docs/specs/java/org/casserole/edit/edit.spec.md
            @Override
            public boolean dispatchKeyEvent(KeyEvent e) {
                if (e.getID() != KeyEvent.KEY_PRESSED) {
                    return false;
                }
                boolean ctrl = (e.getModifiersEx() & KeyEvent.CTRL_DOWN_MASK) != 0;
                boolean shift = (e.getModifiersEx() & KeyEvent.SHIFT_DOWN_MASK) != 0;
                if (ctrl && shift && e.getKeyCode() == KeyEvent.VK_D) {
                    e.consume();
                    /**
                     * The runnable splits the focused pane side by side.
                     */
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            splitFocused(true);
                        }
                    });
                    return true;
                }
                if (ctrl && shift && e.getKeyCode() == KeyEvent.VK_E) {
                    e.consume();
                    /**
                     * The runnable splits the focused pane one above the other.
                     */
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            splitFocused(false);
                        }
                    });
                    return true;
                }
                if (ctrl && shift && e.getKeyCode() == KeyEvent.VK_W) {
                    e.consume();
                    /**
                     * The runnable closes the focused pane.
                     */
                    SwingUtilities.invokeLater(new Runnable() {
                        // @aa-sdd PK-1400 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
                        @Override
                        public void run() {
                            closeFocusedPane();
                        }
                    });
                    return true;
                }
                if (ConsoleCopyChord.kind(e.getKeyCode(), ctrl, shift) == ConsoleCopyChord.Kind.COPY) {
                    if (!isTerminalFocused()) {
                        return false;
                    }
                    e.consume();
                    copyConsoleHighlight();
                    return true;
                }
                boolean alt = (e.getModifiersEx() & KeyEvent.ALT_DOWN_MASK) != 0;
                if (ctrl && !alt && e.getKeyCode() == KeyEvent.VK_Z) {
                    if (!isTerminalFocused()) {
                        return false;
                    }
                    e.consume();
                    if (shift) {
                        writeRedoChord();
                    } else {
                        writeUndoChord();
                    }
                    return true;
                }
                if (e.getKeyCode() != KeyEvent.VK_V || !ctrl) {
                    return false;
                }
                if (!isTerminalFocused()) {
                    return false;
                }
                e.consume();
                pasteFromClipboardViaDialog();
                return true;
            }
        });
    }

    /**
     * The {@code isTerminalFocused} method reports whether a terminal pane owns the keyboard focus.
     * The result is true when {@link #sessionForFocus} finds a pane.
     *
     * @return True when a terminal pane has focus.
     */
    private boolean isTerminalFocused() {
        return sessionForFocus() != null;
    }

    /**
     * The {@code copyConsoleHighlight} method copies the terminal highlight.
     * A null clipboard text returns immediately.
     * The text is placed on the system clipboard.
     * A busy clipboard leaves the clipboard unchanged.
     */
    private void copyConsoleHighlight() {
        String text = ConsoleCopyChord.textForClipboard(terminalSelection());
        if (text == null) {
            return;
        }
        try {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(text), null);
        } catch (IllegalStateException busy) {
            // The clipboard stays as it is. The console still writes nothing.
        }
    }

    /**
     * The {@code pasteFromClipboardViaDialog} method opens the editor with the clipboard text.
     * A missing clipboard returns immediately.
     * A clipboard without string data returns immediately.
     * A null or empty string returns immediately.
     * The text is normalized and then opened.
     * A clipboard failure is ignored.
     */
    private void pasteFromClipboardViaDialog() {
        try {
            Transferable t = Toolkit.getDefaultToolkit().getSystemClipboard().getContents(null);
            if (t == null || !t.isDataFlavorSupported(DataFlavor.stringFlavor)) {
                return;
            }
            String text = (String) t.getTransferData(DataFlavor.stringFlavor);
            if (text == null || text.length() == 0) {
                return;
            }
            openPasteDialog(normalizeNewlines(text));
        } catch (Exception ignored) {
            // clipboard unavailable
        }
    }

    /**
     * The {@code openPasteDialog} method shows the paste editor.
     * On the Swing thread the editor runs immediately.
     * Off that thread the editor is posted to the Swing thread.
     * OK sends the edited text as a paste.
     * A cancel does nothing.
     *
     * @param text The initial text.
     */
    private void openPasteDialog(final String text) {
        /**
         * The runnable shows the paste editor.
         * A dialog that is not accepted returns immediately.
         * A null edit returns immediately.
         * An empty edit returns immediately.
         * A text longer than {@link #MAX_PASTE_CHARS} shows a Load File error.
         * An accepted text is sent as a paste and the terminal takes focus.
         * A send failure shows a Load File error.
         */
        Runnable show = new Runnable() {
            @Override
            public void run() {
                Font editorFont = requireFocused().getPanel().getTerminalFont().deriveFont(
                        Font.PLAIN, (float) connectionPanel.getFontSize());
                PasteEditorDialog dialog = new PasteEditorDialog(
                        SshClientApp.this, theme, text, editorFont);
                dialog.setVisible(true);
                if (!dialog.isAccepted()) {
                    return;
                }
                String edited = dialog.getEditedText();
                if (edited == null) {
                    return;
                }
                edited = normalizeNewlines(edited);
                if (edited.length() == 0) {
                    return;
                }
                if (edited.length() > MAX_PASTE_CHARS) {
                    showSendFileError("Paste exceeds " + MAX_PASTE_CHARS + " characters.");
                    return;
                }
                try {
                    requireFocused().getController().sendPaste(edited);
                    requireFocused().getPanel().requestTerminalFocus();
                } catch (Exception ex) {
                    String message = ex.getMessage();
                    if (message == null || message.length() == 0) {
                        message = ex.getClass().getSimpleName();
                    }
                    showSendFileError(message);
                }
            }
        };
        if (SwingUtilities.isEventDispatchThread()) {
            show.run();
        } else {
            SwingUtilities.invokeLater(show);
        }
    }

    /**
     * The {@code showSendFileError} method shows a Load File error.
     * The title is {@code Load File}.
     *
     * @param message The reason shown to the user.
     */
    private void showSendFileError(final String message) {
        showNotice("Load File", message);
    }

    /**
     * The {@code showNotice} method shows an error dialog on the Swing thread.
     *
     * @param title The dialog title.
     * @param message The reason shown to the user.
     */
    private void showNotice(final String title, final String message) {
        /**
         * The runnable shows the error dialog.
         * The message type is an error.
         */
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                JOptionPane.showMessageDialog(
                        SshClientApp.this,
                        message,
                        title,
                        JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    /**
     * The {@code sessionConnecting} method marks a pane as connecting.
     * A pane that is not focused only refreshes the Aetheris user list.
     * The focused pane is selected.
     * A connecting pass does not seat the graph.
     * The link word becomes {@code Connecting}.
     * The status line and the focused user are refreshed.
     *
     * @param session The pane that is opening a connection.
     */
    @Override
    public void sessionConnecting(TerminalSession session) {
        if (session != focused) {
            refreshAetherisUsers();
            return;
        }
        selectSession(session);
        linkWord = "Connecting";
        paintFrameStatus();
        refreshFocusedUser();
    }

    /**
     * The {@code sessionConnected} method attaches a live connector.
     * The terminal attaches the connector.
     * {@link #aimSession} arms the listener when the connector speaks AMWP.
     * A pane that is not focused only refreshes the Aetheris user list.
     *
     * The focused pane is selected.
     * A connected connector applies {@link FoldingPanel.Beat#CONNECTED}.
     * Any other result opens the connection fields.
     * The remote server and the port are remembered.
     * The terminal takes focus.
     * The Aetheris tab is refreshed and may be restored.
     * The Graph tab is not selected on this turn.
     * The focused user and the Aetheris user list are refreshed.
     *
     * @param session The pane that connected.
     * @param connector The live connector. It may be null.
     * @param host The remote server address.
     * @param port The remote port.
     */
    @Override
    public void sessionConnected(TerminalSession session, SshTtyConnector connector, String host, int port) {
        session.getPanel().attachSession(connector);
        aimSession(session, connector);
        askPaneEngine(session);
        if (session != focused) {
            refreshAetherisUsers();
            return;
        }
        selectSession(session);
        if (connector != null && connector.isConnected()) {
            foldingPanel.apply(FoldingPanel.Beat.CONNECTED);
        } else if (foldingPanel != null) {
            foldingPanel.showFields();
        }
        rememberConnected(host, port);
        session.getPanel().requestTerminalFocus();
        refreshAetherisTab();
        maybeRestoreProductTab();
        refreshFocusedUser();
        refreshAetherisUsers();
    }

    /**
     * The {@code sessionDisconnected} method stops one pane.
     * {@link #dropSession} drops the listener record.
     * The terminal stops the session.
     * A pane that is not focused only refreshes the Aetheris user list.
     *
     * The focused pane is selected and the Aetheris tab is refreshed.
     * A null message sets the status to disconnected.
     * A blank message sets the status to disconnected.
     * Any other message is stored as {@code Disconnected: } plus the message.
     * That message is also shown in a warning dialog titled {@code Disconnected}.
     * The focused user is refreshed.
     *
     * @param session The pane that disconnected.
     * @param connector The connector captured before it was cleared.
     * @param message The disconnect reason. A null or blank value shows no dialog.
     */
    @Override
    public void sessionDisconnected(TerminalSession session, SshTtyConnector connector, String message) {
        if (session != null) {
            session.clearEngineAsked();
        }
        dropSession(session, connector);
        session.getPanel().stopSession();
        if (session != focused) {
            refreshAetherisUsers();
            return;
        }
        selectSession(session);
        refreshAetherisTab();
        if (message == null || message.trim().length() == 0) {
            setStatusDisconnected();
        } else {
            rememberLink("Disconnected: " + message);
            JOptionPane.showMessageDialog(
                SshClientApp.this,
                message,
                "Disconnected",
                JOptionPane.WARNING_MESSAGE);
        }
        refreshFocusedUser();
    }

    /**
     * The {@code sessionError} method reports a failed connection.
     * {@link #dropSession} drops the listener record.
     * The terminal stops the session.
     * A pane that is not focused only refreshes the Aetheris user list.
     * The focused pane is selected.
     * The link word becomes {@code Disconnected: } plus the message.
     * The focused user and the Aetheris user list are refreshed.
     * An error dialog titled {@code Connection failed} shows the message.
     *
     * @param session The pane that failed.
     * @param connector The connector captured before it was cleared.
     * @param message The failure text.
     */
    @Override
    public void sessionError(TerminalSession session, SshTtyConnector connector, String message) {
        if (session != null) {
            session.clearEngineAsked();
        }
        dropSession(session, connector);
        session.getPanel().stopSession();
        if (session != focused) {
            refreshAetherisUsers();
            return;
        }
        selectSession(session);
        rememberLink("Disconnected: " + message);
        refreshFocusedUser();
        refreshAetherisUsers();
        JOptionPane.showMessageDialog(
            SshClientApp.this,
            message,
            "Connection failed",
            JOptionPane.ERROR_MESSAGE);
    }

    /**
     * The {@code buildConnectRequest} method copies the connection form.
     * The columns and rows come from the pane's preferred terminal size.
     * The remote server, port, username, password, and mode come from the connection panel.
     * The idle timeout comes from the properties.
     *
     * @param session The pane whose terminal size is read.
     * @return The request passed to the session controller.
     */
    private SshSessionController.ConnectRequest buildConnectRequest(TerminalSession session) {
        TermSize size = session.getPanel().getPreferredTermSize();
        return new SshSessionController.ConnectRequest(
            connectionPanel.getHost(),
            connectionPanel.getPort(),
            connectionPanel.getUsername(),
            connectionPanel.getPassword(),
            connectionPanel.getMode(),
            size.getColumns(),
            size.getRows(),
            properties.getIdleTimeoutMs());
    }

    /**
     * The {@code setStatusDisconnected} method shows a disconnected client.
     * The link word becomes {@code Disconnected}.
     * The focused user label is refreshed.
     */
    private void setStatusDisconnected() {
        rememberLink("Disconnected");
        refreshFocusedUser();
    }

    /**
     * The {@code rememberConnected} method stores a live link.
     * The link word becomes {@code Connected}.
     * A null server address is stored as an empty string.
     * The port is stored as a decimal string.
     * The status line is repainted.
     *
     * @param host The remote server address. A null value is stored as empty.
     * @param port The remote port.
     */
    private void rememberConnected(String host, int port) {
        linkWord = "Connected";
        linkHost = host == null ? "" : host;
        linkPort = Integer.toString(port);
        paintFrameStatus();
    }

    /**
     * The {@code rememberLink} method stores the link word.
     * A null word becomes {@code Disconnected}.
     * The status line is repainted.
     *
     * @param word The link word.
     */
    private void rememberLink(String word) {
        linkWord = word == null ? "Disconnected" : word;
        paintFrameStatus();
    }

    /**
     * The {@code paintFrameStatus} method paints the status line for the selected product tab.
     * A missing status label, tab strip, notebook, or connection panel returns immediately.
     * The folding panel receives the link word when it exists.
     *
     * The Aetheris tab uses the stored Aetheris line.
     * A missing stored line uses the notebook strip.
     * The SSH tab joins the west link text, the mood gate, and the facts.
     * The Graph tab calls {@link Vt100StatusLine#graphStrip}.
     * That strip leaves the estimate off.
     * The heatbar paints that count.
     * The facts use the mode property value, the shell air word, and the model for that tab.
     * The Graph tab's model is {@link AetherisNotebookPanel#graphEngine}.
     * The SSH tab's model is the focused pane.
     * A path-shaped llama-openapi id shows the configured alias.
     * A pane that has not reported a model uses {@code ollama}.
     * A graph with no stored model uses {@code pool}.
     * A canvas cell is not the SSH word.
     * The mood gate is true when the focused vault user has an SSH mood line.
     * The heat bar follows the selected tab.
     */
    private void paintFrameStatus() {
        if (statusLabel == null || productTabs == null || aetherisPanel == null || connectionPanel == null) {
            return;
        }
        if (foldingPanel != null) {
            foldingPanel.showLink(linkWord);
        }
        if (productTabs.getSelectedIndex() == 1) {
            String line = aetherisStatusText;
            if (line == null) {
                line = aetherisPanel.aetherisStripLine();
            }
            statusLabel.setText(line);
            feedComposerHeat();
            return;
        }
        String mode = connectionPanel.getMode().getPropertyValue();
        String picked = Vt100StatusLine.plateEngine(
                productTabs.getSelectedIndex(), sshPaneEngine(), aetherisPanel.graphEngine());
        String facts = Vt100StatusLine.facts(mode, aetherisPanel.shellAirWord(),
                AetherisNotebookPanel.shownEngine(picked));
        String west = Vt100StatusLine.west(linkWord, linkHost, linkPort);
        boolean moodGate = aetherisPanel.sshMoodLineFor(focusedVaultUser()) != null;
        String joined = productTabs.getSelectedIndex() == 2
                ? Vt100StatusLine.graphStrip(west, moodGate, facts)
                : Vt100StatusLine.join(west, moodGate, facts);
        statusLabel.setText(joined);
        feedComposerHeat();
    }

    /**
     * The {@code feedComposerHeat} method paints the token estimate.
     * A missing bar, notebook, or tab strip returns immediately.
     * The Aetheris tab uses the notebook ring count and the ring window.
     * The Graph tab paints the count the model lane published for the focused login.
     * That count is the graph conversation for that login. Another login keeps its own window.
     * The tick does not take the session lock. It does not count the window.
     * The budget is {@link AetherisNotebookPanel#heatBudget} for that login's graph model.
     *
     * The SSH tab uses {@link #focusedLiveCount}.
     * The budget is {@link AetherisNotebookPanel#heatBudget} for the model already selected on this pane.
     * A canvas copy does not replace that model.
     * The bar shows that guess and budget.
     * The word label uses the bar's word and ink.
     *
     */
    private void feedComposerHeat() { // @aa-sdd PK-1422 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
        if (composerHeat == null || aetherisPanel == null || productTabs == null) {
            return;
        }
        int guess;
        int budget;
        int index = productTabs.getSelectedIndex();
        if (index == 2) {
            String login = liveUserName(focused);
            guess = GraphDesk.dslHeat(login);
            budget = aetherisPanel.heatBudget(aetherisPanel.graphEngine(focusedVaultUser()));
        } else if (ToolsThinking.front(index) == ToolsThinking.Plate.AETHERIS) {
            guess = aetherisPanel.tokenRingUsed();
            budget = aetherisPanel.tokenRingWindow();
        } else {
            // The focused pane's stored integer. The walk posted it.
            // @aa-sdd PK-1088 docs/specs/common/formal-plan.spec.md
            guess = focusedLiveCount();
            budget = aetherisPanel.heatBudget(sshPaneEngine());
        }
        composerHeat.showHeuristic(guess, budget);
        composerWord.setText(composerHeat.word());
        composerWord.setForeground(composerHeat.ink());
    }

    /**
     * The {@code sessionMemoryText} method returns the focused pane's session text.
     * A missing pane or panel returns an empty string.
     * A null panel text returns an empty string.
     *
     *
     * @return The session text, or an empty string.
     */
    private String sessionMemoryText() {
        if (focused == null || focused.getPanel() == null) {
            return "";
        }
        String text = focused.getPanel().sessionMemoryText();
        if (text == null) {
            return "";
        }
        return text;
    }

    /**
     * The {@code sshLiveCount} method measures the focused SSH pane.
     * The unsent line comes from the focused panel.
     * A missing panel uses an empty draft.
     * A held Roux tally uses {@link StoredCountEstimator} on an empty transcript as the base.
     * That path adds the draft through {@link #countDraft}.
     * Any other path counts the session text and the draft.
     *
     *
     * @return The integer the token window opens on.
     */
    private int sshLiveCount() {
        String draft = "";
        if (focused != null && focused.getPanel() != null) {
            draft = focused.getPanel().liveLine();
        }
        String user = focusedVaultUser();
        if (aetherisPanel.rouxSessionHeld(user)) {
            // @aa-sdd PK-1105 docs/specs/common/formal-plan.spec.md
            int base = new StoredCountEstimator(user, aetherisPanel.rouxSessionUsed(user))
                    .estimate(Transcript.empty());
            return countDraft(true, base, "", draft);
        }
        return countDraft(false, 0, sessionMemoryText(), draft);
    }

    /**
     * The {@code focusedLiveCount} method returns the stored estimate for the focused pane.
     * A missing pane or panel returns one.
     * The value is the panel's live count.
     *
     // @aa-sdd PK-1088 docs/specs/common/formal-plan.spec.md
     *
     * @return The focused pane's stored estimate.
     */
    private int focusedLiveCount() {
        if (focused == null || focused.getPanel() == null) {
            return 1;
        }
        return focused.getPanel().liveCount();
    }

    /**
     * The {@code countDraft} method turns one snapshot into an estimate.
     * A null draft becomes an empty string.
     * A null memory becomes an empty string.
     * A held tally with an empty draft returns the base.
     * A held tally with a draft adds {@link HeuristicTokenCounter} of that draft to the base.
     *
     * An unheld draft that is not already at the end of the memory is counted with the memory.
     * Any other unheld snapshot counts the memory alone.
     * Those unheld counts use {@link Vt100TokenWindow#heuristic}.
     *
     // @aa-sdd PK-1088 docs/specs/common/formal-plan.spec.md
     *
     * @param held True when a Roux tally is the base.
     * @param base The held integer.
     * @param memory The session text.
     * @param draft The unsent line.
     * @return The estimate.
     */
    private static int countDraft(boolean held, int base, String memory, String draft) {
        if (draft == null) {
            draft = "";
        }
        if (memory == null) {
            memory = "";
        }
        if (held) {
            if (draft.length() == 0) {
                return base;
            }
            return base + new HeuristicTokenCounter().count(draft);
        }
        if (draft.length() > 0 && !memory.endsWith(draft)) {
            return Vt100TokenWindow.heuristic(memory + draft);
        }
        return Vt100TokenWindow.heuristic(memory);
    }

    // @aa-sdd aetheris-plan-f-281.001.md
    /**
     * The {@code llamaBase} method reads {@code spring.ai.llama-openapi.base-url}.
     * A missing resource, a bad document, or a blank value returns {@code http://127.0.0.1:3333}.
     * A trailing slash is removed.
     *
     * @return The return value is the base URL with no trailing slash.
     */
    private static String llamaBase() {
        String base = llamaYamlText("base-url");
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        if (base.length() == 0) {
            return "http://127.0.0.1:3333";
        }
        return base;
    }

    // @aa-sdd aetheris-plan-f-281.001.md
    /**
     * The {@code llamaKey} method reads {@code spring.ai.llama-openapi.api-key}.
     * A missing key returns an empty string.
     * The value is not written to a log.
     *
     * @return The return value is the key, or an empty string.
     */
    private static String llamaKey() {
        return llamaYamlText("api-key");
    }

    /**
     * The {@code llamaYamlText} method reads one string under {@code spring.ai.llama-openapi}.
     * A missing resource returns an empty string.
     * A document that is not a map returns an empty string.
     * A value that is not a string returns an empty string.
     *
     * @param key The key is {@code base-url} or {@code api-key}.
     * @return The return value is the trimmed text, or an empty string.
     */
    private static String llamaYamlText(String key) {
        InputStream in = SshClientApp.class.getResourceAsStream("/application.yaml");
        if (in == null) {
            return "";
        }
        try {
            Object loaded = new Yaml().load(in);
            Map<?, ?> root = llamaMap(loaded);
            if (root == null) {
                return "";
            }
            Map<?, ?> spring = llamaMap(root.get("spring"));
            if (spring == null) {
                return "";
            }
            Map<?, ?> ai = llamaMap(spring.get("ai"));
            if (ai == null) {
                return "";
            }
            Map<?, ?> llama = llamaMap(ai.get("llama-openapi"));
            if (llama == null) {
                return "";
            }
            Object value = llama.get(key);
            if (!(value instanceof String)) {
                return "";
            }
            return ((String) value).trim();
        } catch (RuntimeException ex) {
            return "";
        } finally {
            try {
                in.close();
            } catch (IOException closed) {
                // The text already left the stream.
            }
        }
    }

    /**
     * The {@code llamaMap} method returns a map value.
     * A value that is not a map returns null.
     *
     * @param value The value is one yaml node. The value may be null.
     * @return The return value is that map, or null.
     */
    private static Map<?, ?> llamaMap(Object value) {
        if (value instanceof Map<?, ?>) {
            return (Map<?, ?>) value;
        }
        return null;
    }

    // @aa-sdd aetheris-plan-f-281.001.md
    /**
     * The {@code askTokenizer} method posts one prompt to {@code /tokenize}.
     * The call uses the yaml base URL.
     * A blank API key omits {@code Authorization}.
     * The timeout is two seconds.
     * A status outside 2xx returns {@code -1}.
     * A missing {@code tokens} array returns {@code -1}.
     * The method does not log the key.
     *
     * @param prompt The prompt is the shell text.
     * @return The return value is the token length, or {@code -1} on a miss.
     */
    private static int askTokenizer(String prompt) {
        String key = llamaKey();
        String body = LlamaCppLlmService.tokenizeBody(prompt);
        try {
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(2))
                    .followRedirects(HttpClient.Redirect.NEVER)
                    .build();
            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(llamaBase() + LlamaCppLlmService.TOKENIZE_PATH))
                    .timeout(Duration.ofSeconds(2))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8));
            if (key.length() > 0) {
                builder.header("Authorization", "Bearer " + key);
            }
            HttpResponse<String> response = client.send(builder.build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                return -1;
            }
            return LlamaCppLlmService.tokenCount(response.body());
        } catch (Exception ex) {
            return -1;
        }
    }

    /**
     * The {@code sessionVaultUser} method returns the vault name for one pane.
     * A null session returns an empty string.
     * A missing notebook returns an empty string.
     * A missing last request, or a null username, returns an empty string.
     * Any other username is passed through the notebook vault name.
     *
     * @param session The pane.
     * @return The vault name, or an empty string.
     */
    private String sessionVaultUser(TerminalSession session) {
        if (session == null || aetherisPanel == null) {
            return "";
        }
        SshSessionController.ConnectRequest last = session.getLastRequest();
        if (last == null || last.getUsername() == null) {
            return "";
        }
        return aetherisPanel.vaultName(last.getUsername());
    }

    /**
     * The {@code offerSshEdit} method posts one edit for a pane.
     * A null session returns immediately.
     * A missing panel returns immediately.
     * The queue is started.
     * The edit number increases by one.
     * Older edits that have not started are dropped by the queue.
     *
     // @aa-sdd PK-1088 docs/specs/common/formal-plan.spec.md
     *
     * @param session The pane whose line changed, or the pane now in front.
     */
    private void offerSshEdit(TerminalSession session) {
        if (session == null || session.getPanel() == null) {
            return;
        }
        sshEdits.ensureStarted();
        long sequence = ++sshEditSeq;
        sshEdits.offer(new SshEdit(sequence, session));
    }

    /**
     * The {@code copySshSeat} method copies one pane on the Swing thread.
     * A null edit returns null.
     * An edit older than {@code sshEditSeq} returns null.
     * A missing session or panel returns null.
     * The copy holds the unsent line, the session text, the vault user, and the engine word.
     * A held Roux tally stores the estimator result as the base.
     * Any other copy stores a base of zero.
     *
     * @param edit The posted pane.
     * @return The snapshot, or null when a later post owns the count.
     */
    private SshSeat copySshSeat(SshEdit edit) {
        if (edit == null || edit.sequence < sshEditSeq || edit.session == null || edit.session.getPanel() == null) {
            return null;
        }
        String draft = edit.session.getPanel().liveLine();
        String memory = edit.session.getPanel().sessionMemoryText();
        String user = sessionVaultUser(edit.session);
        boolean held = aetherisPanel != null && aetherisPanel.rouxSessionHeld(user);
        int base = 0;
        if (held) {
            base = new StoredCountEstimator(user, aetherisPanel.rouxSessionUsed(user))
                    .estimate(Transcript.empty());
        }
        String engine = edit.session.engineLabel();
        return new SshSeat(edit.sequence, edit.session, held, base, memory, draft, user, engine);
    }

    // @aa-sdd PK-1088 docs/specs/common/formal-plan.spec.md
    /**
     * The {@code SshEdit} is one posted SSH edit.
     * The sequence is the newest number at the time it was offered.
     * The session is the pane to copy.
     */
    // @aa-sdd PK-937 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
    // @aa-sdd PK-219 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
    private static final class SshEdit {
        private final long sequence;
        private final TerminalSession session;

        /**
         * The constructor stores the sequence and the pane.
         *
         * @param sequence The edit number.
         * @param session The pane to copy.
         */
        private SshEdit(long sequence, TerminalSession session) {
            this.sequence = sequence;
            this.session = session;
        }
    }

    // @aa-sdd PK-1088 docs/specs/common/formal-plan.spec.md
    /**
     * The {@code SshSeat} is the text snapshot a count runs on.
     * The strings are copied before the worker counts them.
     * A null memory is stored as an empty string.
     * A null draft is stored as an empty string.
     * A null user is stored as an empty string.
     * A null engine is stored as an empty string.
     */
    // @aa-sdd PK-1328 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
    // @aa-sdd PK-219 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
    private static final class SshSeat {
        private final long sequence;
        private final TerminalSession session;
        private final boolean held;
        private final int base;
        private final String memory;
        private final String draft;
        private final String user;
        private final String engine;

        /**
         * The constructor stores one snapshot.
         * A null memory becomes an empty string.
         * A null draft becomes an empty string.
         * A null user becomes an empty string.
         * A null engine becomes an empty string.
         *
         * @param sequence The edit number.
         * @param session The pane the text came from.
         * @param held True when a Roux tally is the base.
         * @param base The held integer.
         * @param memory The session text.
         * @param draft The unsent line.
         * @param user The vault user.
         * @param engine The selected model word.
         */
        private SshSeat(long sequence, TerminalSession session, boolean held, int base, String memory, String draft,
                String user, String engine) {
            this.sequence = sequence;
            this.session = session;
            this.held = held;
            this.base = base;
            this.memory = memory == null ? "" : memory;
            this.draft = draft == null ? "" : draft;
            this.user = user == null ? "" : user;
            this.engine = engine == null ? "" : engine;
        }
    }

    /**
     * The {@code SshEditQueue} counts SSH line edits off the Swing thread.
     * The queue keeps only the newest edit that has not started.
     * The worker copies the snapshot on the Swing thread.
     * The worker does not paint.
     * The keyboard path does not wait for the worker.
     *
     // @aa-sdd PK-1088 docs/specs/common/formal-plan.spec.md
     */
    // @aa-sdd PK-1328 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
    // @aa-sdd PK-773 docs/specs/common/stages.spec.md
    // @aa-sdd PK-646 docs/specs/common/formal-plan.spec.md
    // @aa-sdd PK-647 docs/specs/common/formal-plan.spec.md
    // @aa-sdd PK-223 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
    // @aa-sdd PK-1171 docs/specs/rust/aetheris/aetheris-client/src/chrome.spec.md
    // @aa-sdd PK-695 docs/specs/common/pre-plan.spec.md
    // @aa-sdd PK-247 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
    // @aa-sdd PK-219 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
    private final class SshEditQueue implements Runnable {
        private final ArrayDeque<SshEdit> pending = new ArrayDeque<SshEdit>();
        private final HashMap<TerminalSession, String> lastPayload = new HashMap<TerminalSession, String>();
        private final HashMap<TerminalSession, Integer> lastCount = new HashMap<TerminalSession, Integer>();
        private final Object gate = new Object();
        private final Thread thread;
        private boolean started;

        /**
         * The constructor creates the daemon thread.
         * The thread name is {@code ssh-token-edit}.
         * The thread is not started here.
         */
        SshEditQueue() {
            thread = new Thread(this, "ssh-token-edit");
            thread.setDaemon(true);
        }

        /**
         * The {@code ensureStarted} method starts the worker once.
         * A started queue returns immediately.
         * The check is repeated under the gate before {@code start} is called.
         */
        void ensureStarted() {
            if (started) {
                return;
            }
            synchronized (gate) {
                if (started) {
                    return;
                }
                thread.start();
                started = true;
            }
        }

        /**
         * The {@code offer} method keeps only the newest edit.
         * The call is expected on the Swing thread.
         * The pending queue is cleared.
         * The new edit is added.
         * Waiting workers are notified.
         *
         * @param edit The pane post.
         */
        void offer(SshEdit edit) {
            synchronized (gate) {
                pending.clear();
                pending.addLast(edit);
                gate.notifyAll();
            }
        }

        /**
         * The {@code run} method counts edits until the process ends.
         * A null take is skipped.
         * An edit that already has a newer one waiting is skipped.
         * A null snapshot is skipped.
         * A snapshot older than {@code sshEditSeq} is skipped.
         * A count that throws is skipped.
         * A llama-openapi word tokenizes the shell prompt.
         * Any other word calls {@link SshClientApp#countDraft}.
         * A snapshot that became old during the count is skipped.
         * {@link #paintLater} posts the count to the Swing thread.
         */
        @Override
        public void run() {
            while (true) {
                SshEdit edit = take();
                if (edit == null || newerWaiting()) {
                    continue;
                }
                SshSeat seat = capture(edit);
                if (seat == null || seat.sequence < sshEditSeq) {
                    continue;
                }
                int count;
                try {
                    count = countSeat(seat);
                } catch (Exception ex) {
                    continue;
                }
                if (seat.sequence < sshEditSeq) {
                    continue;
                }
                paintLater(seat, count);
            }
        }

        /**
         * The {@code take} method waits for the next edit.
         * An empty queue waits on the gate.
         * An interrupt leaves the wait and tries again.
         * The first pending edit is removed and returned.
         *
         * @return The next edit.
         */
        private SshEdit take() {
            synchronized (gate) {
                while (pending.isEmpty()) {
                    try {
                        gate.wait();
                    } catch (InterruptedException ex) {
                        // The frame lives with the app. The seat stays up.
                    }
                }
                return pending.removeFirst();
            }
        }

        // @aa-sdd aetheris-plan-f-281.001.md
        /**
         * The {@code countSeat} method counts one snapshot.
         * A word that does not start with {@code llama-openapi} calls {@link SshClientApp#countDraft}.
         * A llama-openapi word asks the seated shell for the prompt.
         * The same payload as the last attempt does not call the server again.
         * A stored tokenize count is painted when that payload matches, and when a new payload misses.
         * A miss with no stored tokenize count calls {@link SshClientApp#countDraft}.
         * The prompt is copied before the POST. The seat map is not held during the POST.
         *
         * @param seat The snapshot to count.
         * @return The estimate.
         */
        private int countSeat(SshSeat seat) {
            String word = Vt100StatusLine.engineWord(seat.engine);
            if (!word.startsWith("llama-openapi")) {
                return countDraft(seat.held, seat.base, seat.memory, seat.draft);
            }
            String prompt = ChatShell.promptTextFor(seat.user, seat.draft);
            if (prompt == null) {
                return missedCount(seat);
            }
            String previous = lastPayload.get(seat.session);
            if (prompt.equals(previous)) {
                Integer stored = lastCount.get(seat.session);
                if (stored != null && stored.intValue() >= 0) {
                    return stored.intValue();
                }
                return countDraft(seat.held, seat.base, seat.memory, seat.draft);
            }
            lastPayload.put(seat.session, prompt);
            int tokens = askTokenizer(prompt);
            if (tokens >= 0) {
                lastCount.put(seat.session, Integer.valueOf(tokens));
                return tokens;
            }
            return missedCount(seat);
        }

        /**
         * The {@code missedCount} method paints a stored tokenize count.
         * A pane with no stored count calls {@link SshClientApp#countDraft}.
         *
         * @param seat The snapshot that missed.
         * @return The estimate.
         */
        private int missedCount(SshSeat seat) {
            Integer stored = lastCount.get(seat.session);
            if (stored != null && stored.intValue() >= 0) {
                return stored.intValue();
            }
            return countDraft(seat.held, seat.base, seat.memory, seat.draft);
        }

        /**
         * The {@code newerWaiting} method reports a newer edit already queued.
         * The result is true when the pending queue is not empty.
         *
         * @return True when a newer edit is waiting.
         */
        private boolean newerWaiting() {
            synchronized (gate) {
                return !pending.isEmpty();
            }
        }

        /**
         * The {@code capture} method copies the pane on the Swing thread and waits.
         * A failure returns null.
         *
         * @param edit The edit to copy.
         * @return The snapshot, or null.
         */
        private SshSeat capture(final SshEdit edit) {
            final SshSeat[] held = new SshSeat[1];
            try {
                /**
                 * The runnable copies the pane.
                 * {@link SshClientApp#copySshSeat} stores the snapshot.
                 */
                SwingUtilities.invokeAndWait(new Runnable() {
                    // @aa-sdd PK-1088 docs/specs/common/formal-plan.spec.md
                    @Override
                    public void run() {
                        held[0] = copySshSeat(edit);
                    }
                });
            } catch (Exception ex) {
                return null;
            }
            return held[0];
        }

        /**
         * The {@code paintLater} method posts the count to the Swing thread.
         *
         * @param seat The snapshot that was counted.
         * @param count The estimate.
         */
        private void paintLater(final SshSeat seat, final int count) {
            /**
             * The runnable stores the count on the pane.
             * A snapshot older than {@code sshEditSeq} returns immediately.
             * A missing session or panel returns immediately.
             * The panel stores the count.
             * The focused pane also repaints the token bar.
             */
            SwingUtilities.invokeLater(new Runnable() {
                // @aa-sdd PK-1088 docs/specs/common/formal-plan.spec.md
                @Override
                public void run() {
                    if (seat.sequence < sshEditSeq) {
                        return;
                    }
                    if (seat.session == null || seat.session.getPanel() == null) {
                        return;
                    }
                    seat.session.getPanel().seatLiveCount(count);
                    if (focused == seat.session) {
                        feedComposerHeat();
                    }
                }
            });
        }
    }

    /**
     * The {@code relayArmedMoods} method sends the console mood to connected AMWP panes.
     * A missing notebook returns immediately.
     * A pane that is not connected is skipped.
     * A missing connector is skipped.
     * A connector that is not AMWP is skipped.
     * A missing username is skipped.
     *
     * {@link MoodDesk#announceBody} builds the body from the told flag, the held mood, and the wanted line.
     * A null body sends nothing.
     * The body is written as UTF-8 on channel A.
     * A successful write stores the wanted line and marks the mood as told.
     * The wanted line is stored before the write, and the mood is marked told.
     * The write runs on the amwp-mood thread.
     * The caller does not take the SSH write lock.
     * A null wanted line is stored as an empty string.
     * A write failure clears the told mark on a later event.
     * The status line is repainted before the write is posted.
     *
     */
    @Override
    public void relayArmedMoods() {
        if (aetherisPanel == null) {
            return;
        }
        final ArrayList<Runnable> writes = new ArrayList<Runnable>();
        for (int i = 0; i < sessions.size(); i++) {
            final TerminalSession session = sessions.get(i);
            if (session.getState() != SshConnectionState.CONNECTED) {
                continue;
            }
            final SshTtyConnector connector = session.getLiveConnector();
            if (connector == null || !connector.isAmwp()) {
                continue;
            }
            SshSessionController.ConnectRequest last = session.getLastRequest();
            if (last == null || last.getUsername() == null || last.getUsername().length() == 0) {
                continue;
            }
            String user = aetherisPanel.vaultName(last.getUsername());
            String want = aetherisPanel.sshMoodLineFor(user);
            String body = MoodDesk.announceBody(session.moodTold(), session.moodHeld(), want);
            if (body == null) {
                continue;
            }
            final byte[] payload;
            try {
                byte[] utf = body.getBytes(StandardCharsets.UTF_8);
                payload = AmwpCodec.scopeAPayload(0, 1, null, utf);
            } catch (Exception ignored) {
                continue;
            }
            final String held = want == null ? "" : want;
            session.setMoodHeld(held);
            session.setMoodTold(true);
            writes.add(new Runnable() {
                /**
                 * The {@code run} method writes one mood frame on channel A.
                 * {@code writeAmwp} sends the payload as data.
                 * A write that throws posts a later event-thread turn that clears the told mark.
                 * That later turn does not send the frame again.
                 * A successful write leaves the told mark set and posts nothing.
                 */
                @Override
                public void run() {
                    try {
                        connector.writeAmwp(AmwpConstants.CHANNEL_A, AmwpConstants.TYPE_DATA, payload);
                    } catch (Exception ignored) {
                        SwingUtilities.invokeLater(new Runnable() {
                            /**
                             * The {@code run} method clears the told mark after a failed mood write.
                             * {@link TerminalSession#setMoodTold} is called with false.
                             * The held mood line is left as it was stored.
                             * The frame is not written again.
                             */
                            @Override
                            public void run() {
                                session.setMoodTold(false);
                            }
                        });
                    }
                }
            });
        }
        // The strip follows the seat. The switch off clears SSH mood. The checkbox only makes it available.
        // @aa-sdd PK-1092 docs/specs/common/formal-plan.spec.md
        paintFrameStatus();
        if (writes.isEmpty()) {
            return;
        }
        postMoodWrite(new Runnable() {
            /**
             * The {@code run} method sends each mood frame that was posted.
             * The writes run in list order.
             * The list is not cleared.
             * The status line is not painted here.
             */
            @Override
            public void run() {
                for (int w = 0; w < writes.size(); w++) {
                    writes.get(w).run();
                }
            }
        });
    }

    /**
     * The method posts one mood write off the caller.
     * The thread is named {@code amwp-mood}.
     * The thread is a daemon.
     * A null write returns and starts nothing.
     * The caller does not wait.
     *
     * @param write The write sends the frames.
     */
    static void postMoodWrite(Runnable write) {
        if (write == null) {
            return;
        }
        Thread thread = new Thread(write, "amwp-mood");
        thread.setDaemon(true);
        thread.start();
    }

    /**
     * The {@code sessionMemoryBlocks} method counts non-blank rows.
     * A null text returns zero.
     * An empty text returns zero.
     * Each line is trimmed.
     * A line that still has characters adds one.
     *
     * @param text The session text.
     * @return The row count.
     */
    private static int sessionMemoryBlocks(String text) {
        if (text == null || text.length() == 0) {
            return 0;
        }
        int count = 0;
        int start = 0;
        for (int i = 0; i <= text.length(); i++) {
            if (i == text.length() || text.charAt(i) == '\n') {
                String one = text.substring(start, i).trim();
                if (one.length() > 0) {
                    count = count + 1;
                }
                start = i + 1;
            }
        }
        return count;
    }

    /**
     * The {@code saveFrameState} method stores the frame rectangle and the maximized flag.
     * A maximized frame does not replace the restored rectangle.
     * An iconified frame does not replace the restored rectangle.
     * A normal frame smaller than 400 by 300 does not replace the restored rectangle.
     * The restored origin, width, and height are written when a rectangle exists.
     * The properties file is saved.
     */
    private void saveFrameState() {
        int state = getExtendedState();
        boolean maximized = (state & JFrame.MAXIMIZED_BOTH) == JFrame.MAXIMIZED_BOTH;
        if ((state & JFrame.ICONIFIED) == 0 && !maximized) {
            Rectangle now = getBounds();
            if (now != null && now.width >= 400 && now.height >= 300) {
                normalFrame = new Rectangle(now);
            }
        }
        if (normalFrame != null) {
            properties.setFrameWidth(normalFrame.width);
            properties.setFrameHeight(normalFrame.height);
            properties.setFrameOrigin(normalFrame.x, normalFrame.y);
        }
        properties.setFrameMaximized(maximized);
        properties.save();
    }

    /**
     * The {@code seatOpeningFrame} method places the frame on first open.
     * The preferred size is 1200 by 760.
     * A margin of 32 pixels is kept on the usable screen when the room stays at least 640 by 480.
     * A tighter room uses the full usable width or height.
     * A room below one pixel becomes 640 wide or 480 tall.
     * The preferred size is reduced to that room.
     * A width below 640 is raised to 640 when the usable width allows it.
     * A height below 480 is raised to 480 when the usable height allows it.
     * The size is then limited to the usable screen.
     * A size below one pixel becomes one.
     * The frame is centered in the usable screen.
     */
    private void seatOpeningFrame() {
        Rectangle usable = usableScreen();
        int margin = 32;
        int width = 1200;
        int height = 760;
        int roomW = usable.width - (margin * 2);
        int roomH = usable.height - (margin * 2);
        if (roomW < 640) {
            roomW = usable.width;
        }
        if (roomH < 480) {
            roomH = usable.height;
        }
        if (roomW < 1) {
            roomW = 640;
        }
        if (roomH < 1) {
            roomH = 480;
        }
        if (width > roomW) {
            width = roomW;
        }
        if (height > roomH) {
            height = roomH;
        }
        if (width < 640 && usable.width >= 640) {
            width = 640;
        }
        if (height < 480 && usable.height >= 480) {
            height = 480;
        }
        if (width > usable.width) {
            width = usable.width;
        }
        if (height > usable.height) {
            height = usable.height;
        }
        if (width < 1) {
            width = 1;
        }
        if (height < 1) {
            height = 1;
        }
        int x = usable.x + ((usable.width - width) / 2);
        int y = usable.y + ((usable.height - height) / 2);
        setBounds(x, y, width, height);
    }

    /**
     * The {@code usableScreen} method returns the screen minus the taskbar insets.
     * A missing graphics configuration uses the default screen.
     * A width below one pixel ignores the horizontal insets.
     * A height below one pixel ignores the vertical insets.
     *
     * @return The usable rectangle.
     */
    private Rectangle usableScreen() {
        GraphicsConfiguration gc = getGraphicsConfiguration();
        if (gc == null) {
            gc = GraphicsEnvironment.getLocalGraphicsEnvironment()
                    .getDefaultScreenDevice()
                    .getDefaultConfiguration();
        }
        Rectangle bounds = gc.getBounds();
        Insets insets = Toolkit.getDefaultToolkit().getScreenInsets(gc);
        int x = bounds.x + insets.left;
        int y = bounds.y + insets.top;
        int width = bounds.width - insets.left - insets.right;
        int height = bounds.height - insets.top - insets.bottom;
        if (width < 1) {
            x = bounds.x;
            width = bounds.width;
        }
        if (height < 1) {
            y = bounds.y;
            height = bounds.height;
        }
        return new Rectangle(x, y, width, height);
    }

    /**
     * The {@code frameOnScreen} method tests a saved frame rectangle.
     * A null rectangle returns false.
     * A width below 400 returns false.
     * A height below 300 returns false.
     * A rectangle that intersects any screen returns true.
     * Any other rectangle returns false.
     *
     * @param box The saved frame rectangle.
     * @return True when the rectangle meets a screen and the minimum size.
     */
    private boolean frameOnScreen(Rectangle box) {
        if (box == null || box.width < 400 || box.height < 300) {
            return false;
        }
        GraphicsDevice[] devices = GraphicsEnvironment.getLocalGraphicsEnvironment().getScreenDevices();
        for (int i = 0; i < devices.length; i++) {
            Rectangle screen = devices[i].getDefaultConfiguration().getBounds();
            if (screen != null && screen.intersects(box)) {
                return true;
            }
        }
        return false;
    }

    /**
     * The {@code seatGraph} method puts this login's graph on the Graph tab.
     * It calls {@link #seatGraphCanvas} with a null canvas id and returns.
     * A missing username clears the tab and does not mint a model.
     * The conversation is the vault name for that login.
     * This method does not read the username itself.
     */
    private void seatGraph() {
        seatGraphCanvas(null);
    }

    /**
     * The {@code seatGraphCanvas} method posts the graph build and returns.
     * A missing graph host returns and leaves the tab.
     * Enable Graph off returns and leaves the graph tab grey.
     * A null properties store takes that same path.
     * When the graph tab exists, that path disables it.
     * An enabled graph enables that tab when it exists.
     * A missing username clears the tab and does not mint a model.
     * That clear advances {@code graphEpoch}.
     * When the host has a child, a graph pane viewport is noted, then every child is removed, and the host is validated and repainted.
     * A host with no child skips that removal.
     * The rendering seat is cleared when a folding bar exists.
     * A missing folding bar skips that clear.
     * A startup load that has begun and has not finished is finished.
     * A finished startup load is left finished.
     * A null canvas id reads the canvas the notebook has focused.
     * An empty canvas id does the same when a notebook exists.
     * {@link #postGraphRead} schedules {@link #startGraphRead} for that canvas.
     * This turn does not build the pane and does not borrow the vault.
     *
     * @param canvasId The canvas id, or null to read the focused canvas.
     */
    private void seatGraphCanvas(String canvasId) {
        if (graphHost == null) {
            return;
        }
        if (properties == null || !properties.isGraphEnabled()) {
            if (productTabs != null && productTabs.getTabCount() > 2) {
                productTabs.setEnabledAt(2, false);
            }
            return;
        }
        if (productTabs != null && productTabs.getTabCount() > 2) {
            productTabs.setEnabledAt(2, true);
        }
        String username = liveUserName(focused);
        if (username == null || username.isEmpty()) {
            graphEpoch = graphEpoch + 1;
            if (graphHost.getComponentCount() > 0) {
                Component child = graphHost.getComponent(0);
                if (child instanceof GraphPane) {
                    noteGraphView((GraphPane) child);
                }
                graphHost.removeAll();
                graphHost.revalidate();
                graphHost.repaint();
            }
            if (foldingPanel != null) {
                foldingPanel.seatRendering(null);
            }
            if (startupLoadBegun && !startupLoadSpent) {
                finishStartupLoad();
            }
            return;
        }
        String canvas = canvasId;
        if (aetherisPanel != null && (canvas == null || canvas.isEmpty())) {
            canvas = aetherisPanel.focusedCanvasId();
        }
        final String focusedCanvas = canvas;
        // The event thread does not read the vault and does not paint the field.
        // The later event turn seats the empty shell and returns.
        postGraphRead(new Runnable() {
            /**
             * The {@code run} method starts the graph read for the canvas captured on the caller.
             * It calls {@link #startGraphRead} with that canvas id.
             * It does not build the pane itself and does not borrow the vault.
             */
            @Override
            public void run() {
                startGraphRead(focusedCanvas);
            }
        });
    }

    /**
     * The method seats one empty graph shell.
     * The caller is the event thread.
     * The model is the cache. This method does not read the vault and does not paint the field.
     * A missing username returns nothing.
     * {@link #sessionVaultUser} on the focused pane supplies the conversation.
     * {@code GraphDesk.pane} returns the cached pane for that login and conversation.
     * A null pane skips every listener and is returned.
     * A pane with no model, or a missing notebook, skips the listeners below.
     * The font seat and the theme seat still run when the pane itself exists.
     * The model hears the notebook.
     * The model-change runnable opens the graph model and seats the foot band for the vault user when the notebook is present.
     * A missing notebook on that runnable does nothing.
     * The reload runnable returns when the notebook is missing.
     * It returns when the open vault user is missing or is not this login, and the graph is left as it was.
     * A matching login posts {@code GraphDesk.model}.
     * That posted runnable reloads turns through {@code graphDoor} when the notebook is still present.
     * A missing notebook on that posted runnable skips the reload.
     * The sink runnable fills the Reichenbach strip when the notebook is present, and does nothing when it is not.
     * The fast runnable stores the pane fast flag when the notebook is present, and does nothing when it is not.
     * The turn roll returns an empty list when the notebook is missing.
     * Otherwise it returns the notebook turn rows.
     * The roll does not change the pane.
     * The stored fast flag is then shown.
     * The palette runnable stores the pane palette when the notebook is present, and does nothing when it is not.
     * The palette-open runnable opens the palette dialog on the pane window.
     * It does not change the stored palette number.
     * A stored palette of zero or more is shown.
     * A negative stored palette is left unshown.
     * The palette file under {@code .casserole} in the user home is bound to this login vault name.
     * The divider runnable returns when the notebook is missing.
     * It returns when the open vault user is missing or is not this login, and the divider is left.
     * A matching login stores the pane divider in per-mille.
     * A stored divider of zero or more is shown.
     * A negative stored divider is left.
     * The foot supplier returns null when the notebook is missing.
     * Otherwise it returns the graph band for the conversation.
     * It does not build the shell.
     * When a connection bar exists, the pane takes that bar font size.
     * A missing bar leaves the type size alone.
     * A pane hears {@link #focusConnectedUser}.
     * The theme paints the canvas scroll, the inspector scroll, and the user combo.
     * The pane is returned.
     *
     * @param username The login that owns the graph.
     * @return The pane, or null when the username is missing.
     */
    private GraphPane assembleGraph(String username) {
        if (username == null || username.isEmpty()) {
            return null;
        }
        String conversation = sessionVaultUser(focused);
        GraphPane pane = GraphDesk.pane(username, conversation);
        if (pane != null && pane.model() != null && aetherisPanel != null) {
            pane.model().hear(aetherisPanel);
            final String vaultUser = conversation;
            pane.hearModel(new Runnable() {
                /**
                 * The {@code run} method opens the graph model and seats the foot band.
                 * A missing notebook returns and does not open the model.
                 * Any other call opens the graph model, then seats {@code graphBand} for the vault user captured when the pane was built.
                 * The vault is not read here.
                 */
                @Override
                public void run() {
                    if (aetherisPanel != null) {
                        aetherisPanel.openGraphModel();
                        pane.foot(aetherisPanel.graphBand(vaultUser));
                    }
                }
            });
            pane.hearReload(new Runnable() {
                /**
                 * The {@code run} method posts a model reload for this login.
                 * A missing notebook returns and does not post.
                 * A missing open vault user returns and leaves the graph.
                 * An open vault user that is not this login returns and leaves the graph.
                 * A matching login posts {@code GraphDesk.model} and does not reload on this call.
                 */
                @Override
                public void run() {
                    if (aetherisPanel == null) {
                        return;
                    }
                    String open = aetherisPanel.openUsername();
                    if (open == null || !open.equals(aetherisPanel.vaultName(username))) {
                        return;
                    }
                    GraphDesk.model(username, new Runnable() {
                        /**
                         * The {@code run} method reloads the graph turns for this login.
                         * A missing notebook returns and does not reload.
                         * Any other call reloads the notebook turns through {@code graphDoor}.
                         * The shell is not rebuilt here.
                         */
                        @Override
                        public void run() {
                            if (aetherisPanel != null) {
                                GraphDesk.reload(username, aetherisPanel.graphTurns(), graphDoor(username));
                            }
                        }
                    });
                }
            });
            pane.hearSink(new Runnable() {
                /**
                 * The {@code run} method fills the Reichenbach strip from this pane.
                 * A missing notebook returns and leaves the strip.
                 * Any other call fills the strip from the pane.
                 * The graph field is not painted here.
                 */
                @Override
                public void run() {
                    if (aetherisPanel != null) {
                        aetherisPanel.fillReichenbach(pane);
                    }
                }
            });
            pane.hearFast(new Runnable() {
                /**
                 * The {@code run} method stores the pane fast flag.
                 * A missing notebook returns and does not store the flag.
                 * Any other call stores {@code pane.fast()}.
                 * The flag on the pane is not changed here.
                 */
                @Override
                public void run() {
                    if (aetherisPanel != null) {
                        aetherisPanel.keepGraphFast(pane.fast());
                    }
                }
            });
            pane.hearTurns(new GraphPicture.TurnRoll() {
                /**
                 * The {@code rows} method supplies the turn rows for the picture.
                 * A missing notebook returns an empty list.
                 * Any other call returns the notebook turn rows.
                 * The pane is not changed.
                 *
                 * @return The rows, or an empty list when the notebook is missing.
                 */
                @Override
                public java.util.List<GraphPicture.TurnRow> rows() {
                    if (aetherisPanel == null) {
                        return java.util.List.of();
                    }
                    return aetherisPanel.graphTurnRows();
                }
            });
            pane.showFast(aetherisPanel.graphFast());
            pane.hearPalette(new Runnable() {
                /**
                 * The {@code run} method stores the pane palette.
                 * A missing notebook returns and does not store it.
                 * Any other call stores {@code pane.paletteAt()}.
                 * The palette on the pane is not changed here.
                 */
                @Override
                public void run() {
                    if (aetherisPanel != null) {
                        aetherisPanel.keepGraphPalette(pane.paletteAt());
                    }
                }
            });
            pane.hearPaletteOpen(new Runnable() {
                /**
                 * The {@code run} method opens the palette dialog.
                 * The owner is the window that holds the pane.
                 * {@code GraphPaletteDialog.open} is called with that owner and this pane.
                 * The stored palette number is not changed here.
                 */
                @Override
                public void run() {
                    Window owner = SwingUtilities.getWindowAncestor(pane);
                    GraphPaletteDialog.open(owner, pane);
                }
            });
            int storedPalette = aetherisPanel.graphPalette();
            if (storedPalette >= 0) {
                pane.showPalette(storedPalette);
            }
            pane.bindPaletteUser(
                    new File(System.getProperty("user.home"), ".casserole"),
                    aetherisPanel.vaultName(username));
            pane.hearDivider(new Runnable() {
                /**
                 * The {@code run} method stores the pane divider.
                 * A missing notebook returns and does not store it.
                 * A missing open vault user returns and leaves the stored divider.
                 * An open vault user that is not this login returns and leaves the stored divider.
                 * A matching login stores the divider in per-mille.
                 * The divider on the pane is not changed here.
                 */
                @Override
                public void run() {
                    if (aetherisPanel == null) {
                        return;
                    }
                    String open = aetherisPanel.openUsername();
                    if (open == null || !open.equals(aetherisPanel.vaultName(username))) {
                        return;
                    }
                    aetherisPanel.keepGraphDivider(pane.dividerPerMille());
                }
            });
            int dividerShare = aetherisPanel.graphDivider(aetherisPanel.vaultName(username));
            if (dividerShare >= 0) {
                pane.showDivider(dividerShare);
            }
            // The graph-load thread does not build the thinking pane. The event thread does.
            final String vaultName = conversation;
            pane.seatFoot(new Supplier<JComponent>() {
                /**
                 * The {@code get} method supplies the foot band.
                 * A missing notebook returns null.
                 * Any other call returns the graph band for the conversation captured when the pane was built.
                 * The shell is not built here.
                 *
                 * @return The band, or null when the notebook is missing.
                 */
                @Override
                public JComponent get() {
                    if (aetherisPanel == null) {
                        return null;
                    }
                    return aetherisPanel.graphBand(vaultName);
                }
            });
        }
        if (pane != null && connectionPanel != null) {
            pane.typeSize(connectionPanel.getFontSize());
        }
        if (pane != null) {
            pane.hearUser(this::focusConnectedUser);
            theme.applyScrollPane(pane.canvasScroll());
            theme.applyScrollPane(pane.inspectorScroll());
            theme.applyComboBox(pane.userCombo());
        }
        return pane;
    }

    /**
     * The method puts a built pane on the graph tab.
     * A null pane, or a missing host, returns and leaves the tab.
     * A pane that is already the host child marks the startup pane and returns.
     * That path does not remove the child.
     * A picture that has not been posted holds the shell until a picture is posted.
     * A picture that is already posted is not held again by this call.
     * The stored viewport is handed to the pane.
     * A folding bar seats the pane rendering cluster.
     * A missing bar skips that seat.
     * The host children are removed, the pane is placed in the center, and the host is validated and repainted.
     * The startup pane is marked after the pane is shown.
     * The pane is already built. This turn does not read the vault and does not paint the field.
     *
     * @param pane The pane this turn already built.
     */
    private void installGraph(GraphPane pane) {
        if (pane == null || graphHost == null) {
            return;
        }
        if (pane.getParent() == graphHost) {
            markStartupPane();
            return;
        }
        if (!pane.picture().reachPosted()) {
            pane.picture().holdShell();
        }
        restoreGraphView(pane);
        if (foldingPanel != null) {
            foldingPanel.seatRendering(pane.renderingCluster());
        }
        graphHost.removeAll();
        graphHost.add(pane, BorderLayout.CENTER);
        graphHost.revalidate();
        graphHost.repaint();
        markStartupPane();
    }

    /**
     * The method starts the graph build and returns.
     * A missing host returns.
     * A null properties store returns.
     * Enable Graph off returns.
     * A missing username returns.
     * A missing notebook returns.
     * A null or empty canvas id reads the focused canvas.
     * An empty canvas returns.
     * A call off the event thread posts this method again and returns.
     * That post does not seat the shell.
     * A vault that is still another login returns.
     * A missing open vault returns.
     * The first startup load records {@code startupLoadBegun} and the start time.
     * A startup that has already begun, or one that has finished, does not record another start.
     * This turn seats the empty shell and returns.
     * The shell runnable builds the pane and installs it when the build returns a pane.
     * A null build does not install a pane.
     * The shell stays held. The vault is not read on this turn. The field is not painted on this turn.
     * The read runs on {@code graph-load}. That thread does not build Swing and does not wait on this turn.
     * The read holds the login, borrows the vault, and seats the canvas.
     * A borrow that throws seats the canvas with a null connection.
     * The first startup load shows Loading on the graph tab.
     * That read, when it is the startup load, asks the desk to call {@link #markStartupRead} after the seat goes quiet.
     * A later load does not show that word and does not arm that quiet callback.
     * That word stays until the pane is installed and the vault read has finished.
     *
     * @param canvasId The canvas id, or null to read the focused canvas.
     */
    private void startGraphRead(String canvasId) {
        if (graphHost == null || properties == null || !properties.isGraphEnabled()) {
            return;
        }
        String username = liveUserName(focused);
        if (username == null || username.isEmpty() || aetherisPanel == null) {
            return;
        }
        String canvas = canvasId;
        if (canvas == null || canvas.isEmpty()) {
            canvas = aetherisPanel.focusedCanvasId();
        }
        if (canvas == null || canvas.isEmpty()) {
            return;
        }
        if (!SwingUtilities.isEventDispatchThread()) {
            final String posted = canvasId;
            SwingUtilities.invokeLater(new Runnable() {
                /**
                 * The {@code run} method runs the graph read on the event thread.
                 * It calls {@link #startGraphRead} with the canvas id captured off the event thread.
                 * It does not borrow the vault itself.
                 */
                @Override
                public void run() {
                    startGraphRead(posted);
                }
            });
            return;
        }
        String openVault = aetherisPanel.openUsername();
        boolean vaultReady = openVault != null && openVault.length() > 0
                && openVault.equals(aetherisPanel.vaultName(username));
        if (!vaultReady) {
            return;
        }
        final String loadUser = username;
        final String loadCanvas = canvas;
        final boolean watchStartup = !startupLoadSpent && !startupLoadBegun;
        if (watchStartup) {
            startupLoadBegun = true;
            startupLoadAt = System.currentTimeMillis();
        }
        // The event thread seats the empty shell and returns. The read does not build Swing.
        seatShellThenRead(new Runnable() {
            /**
             * The {@code run} method seats the empty shell for the captured login.
             * {@link #assembleGraph} builds the pane.
             * A null build returns and does not install a pane.
             * Any other build is installed on the graph tab.
             * The vault is not borrowed here.
             */
            @Override
            public void run() {
                GraphPane built = assembleGraph(loadUser);
                if (built != null) {
                    installGraph(built);
                }
            }
        }, new Runnable() {
            /**
             * The {@code run} method holds the login and posts the vault read.
             * {@code GraphDesk.hold} runs first.
             * {@code GraphDesk.vault} posts the seat.
             * This call does not borrow the vault and does not build Swing.
             * The caller does not wait for the seat.
             */
            @Override
            public void run() {
                GraphDesk.hold(loadUser);
                GraphDesk.vault(loadUser, new Runnable() {
                    /**
                     * The {@code run} method borrows the vault and seats the canvas.
                     * {@code borrowVault} runs first.
                     * A borrow that throws seats the canvas with a null connection.
                     * A startup load that is being watched asks the desk to call {@link #markStartupRead} when the seat goes quiet.
                     * Any other load returns after the seat and does not arm that callback.
                     * The shell is not built here.
                     */
                    @Override
                    public void run() {
                        try {
                            Connection connection = aetherisPanel.borrowVault();
                            GraphDesk.seat(loadUser, connection, loadCanvas);
                        } catch (SQLException ex) {
                            GraphDesk.seat(loadUser, null, loadCanvas);
                        }
                        if (!watchStartup) {
                            return;
                        }
                        GraphDesk.whenThisSeatQuiets(loadUser, new Runnable() {
                            /**
                             * The {@code run} method records that the startup vault read has gone quiet.
                             * It calls {@link #markStartupRead}.
                             * It does not seat the canvas again.
                             */
                            @Override
                            public void run() {
                                markStartupRead();
                            }
                        });
                    }
                });
            }
        });
        if (watchStartup) {
            showStartupLoad();
        }
    }

    /**
     * The method seats the empty shell on this turn and starts the read.
     * The caller is the event thread.
     * The shell runs and returns. The vault is not read on this turn.
     * The field is not painted on this turn.
     * The read runs on {@code graph-load}. The caller does not wait.
     * A null shell skips that seat. A null read starts nothing.
     *
     * @param shell The shell seats the empty pane.
     * @param read The read borrows the vault.
     */
    static void seatShellThenRead(Runnable shell, Runnable read) {
        if (shell != null) {
            shell.run();
        }
        openGraphLoad(read);
    }

    /**
     * The method names the spinner word for the first startup graph load.
     * Index {@code 2} is the graph tab.
     * A load that has not begun returns null.
     * A startup that has finished returns null.
     * A tab that is not the graph tab returns null.
     * A pane that is installed and a vault read that has finished return null.
     * Any other startup graph tab returns {@link #STARTUP_LOAD_WORD}.
     * None of the arguments are written.
     *
     * @param tab The selected product-tab index.
     * @param begun True after the first startup read is posted.
     * @param paneReady True after that pane is on the graph tab.
     * @param readReady True after that vault read has gone quiet.
     * @param spent True after that startup has finished or was dropped.
     * @return The word Loading, or null.
     */
    static String startupLoadWord(int tab, boolean begun, boolean paneReady, boolean readReady, boolean spent) {
        if (spent || !begun || tab != 2 || (paneReady && readReady)) {
            return null;
        }
        return STARTUP_LOAD_WORD;
    }

    /**
     * The method seats Loading on the graph tab while the first load is open.
     * A load that has not begun returns.
     * A startup that has already finished returns and leaves the seat.
     * A pane that is installed and a vault read that has finished calls {@link #finishStartupLoad} and returns.
     * A finished load returns the rendering spinner to the seat.
     * Another tab clears that seat.
     * A null word clears the startup seat when a folding bar exists and does not start a spinner.
     * A missing bar on that path leaves the seat as it is.
     * A missing spinner is created with {@link #STARTUP_LOAD_WORD}.
     * A hidden spinner starts at the recorded time.
     * A spinner that is already visible is left running.
     * A folding bar seats that spinner.
     * A missing bar leaves the spinner running and unseated.
     */
    private void showStartupLoad() {
        if (!startupLoadBegun || startupLoadSpent) {
            return;
        }
        if (startupPaneReady && startupReadReady) {
            finishStartupLoad();
            return;
        }
        int tab = productTabs == null ? -1 : productTabs.getSelectedIndex();
        if (startupLoadWord(tab, startupLoadBegun, startupPaneReady, startupReadReady, startupLoadSpent) == null) {
            if (foldingPanel != null) {
                foldingPanel.seatStartup(null);
            }
            return;
        }
        if (startupLoading == null) {
            startupLoading = new ReasonSpinner(STARTUP_LOAD_WORD);
        }
        if (!startupLoading.isVisible()) {
            startupLoading.startAt(startupLoadAt);
        }
        if (foldingPanel != null) {
            foldingPanel.seatStartup(startupLoading);
        }
    }

    /**
     * The method records that the startup pane is on the graph tab.
     * A startup that has not begun returns.
     * A startup that has finished returns.
     * Those returns leave {@code startupPaneReady} as it was.
     * Any other call sets {@code startupPaneReady} and calls {@link #showStartupLoad}.
     */
    private void markStartupPane() {
        if (!startupLoadBegun || startupLoadSpent) {
            return;
        }
        startupPaneReady = true;
        showStartupLoad();
    }

    /**
     * The method records that the startup vault read has gone quiet.
     * A startup that has not begun returns.
     * A startup that has finished returns.
     * Those returns leave {@code startupReadReady} as it was.
     * Any other call sets {@code startupReadReady} and calls {@link #showStartupLoad}.
     */
    private void markStartupRead() {
        if (!startupLoadBegun || startupLoadSpent) {
            return;
        }
        startupReadReady = true;
        showStartupLoad();
    }

    /**
     * The method stops the startup spinner.
     * A startup that has already finished returns and leaves the spinner.
     * The spent flag is set, so a later load does not start this spinner.
     * A spinner that exists stops.
     * A null spinner is left null.
     * The rendering spinner returns to the graph seat.
     * A folding bar clears the startup seat.
     * A missing bar does not.
     */
    private void finishStartupLoad() {
        if (startupLoadSpent) {
            return;
        }
        startupLoadSpent = true;
        if (startupLoading != null) {
            startupLoading.stopSpin();
        }
        if (foldingPanel != null) {
            foldingPanel.seatStartup(null);
        }
    }

    /**
     * The method remembers the picture viewport from a seated graph.
     * A null pane returns and does not mark the viewport known.
     * Any other call reads the pane view position and stores the x and the y.
     * {@code graphViewKnown} is set.
     * A later exit writes that point. Zoom is left on the picture.
     *
     * @param pane The pane is the graph that was showing.
     */
    private void noteGraphView(GraphPane pane) {
        if (pane == null) {
            return;
        }
        Point at = pane.viewPosition();
        graphViewX = at.x;
        graphViewY = at.y;
        graphViewKnown = true;
    }

    /**
     * The method hands the stored viewport to the graph once.
     * A second seat in this session keeps the picture where the user left it.
     * A null properties store returns before the handoff and leaves the once-flag clear.
     * A null pane returns before the handoff and leaves the once-flag clear.
     * Any other call sets the once-flag, then hands the stored x and y to the pane.
     * Zoom is not read and not written.
     *
     * @param pane The pane is the graph being shown.
     */
    private void restoreGraphView(GraphPane pane) {
        if (graphViewHeld || properties == null || pane == null) {
            return;
        }
        graphViewHeld = true;
        pane.holdView(properties.getGraphViewX(), properties.getGraphViewY());
    }

    /**
     * The method writes the picture viewport.
     * A null properties store returns and writes nothing.
     * A graph that is still on the tab is read first.
     * A host with no graph pane skips that read.
     * A session that never showed the graph writes nothing.
     * Any other call stores the remembered x and y.
     */
    private void persistGraphView() {
        if (properties == null) {
            return;
        }
        if (graphHost != null && graphHost.getComponentCount() > 0) {
            Component child = graphHost.getComponent(0);
            if (child instanceof GraphPane) {
                noteGraphView((GraphPane) child);
            }
        }
        if (!graphViewKnown) {
            return;
        }
        properties.setGraphView(graphViewX, graphViewY);
    }

    /**
     * The {@code graphDoor} method builds the door for one login.
     * The vault name is the conversation that login graph already stores.
     * A missing notebook uses an empty engine, leaves Thinking off, and passes null call options.
     * The engine and the Thinking flag are that user seat when the notebook is present.
     * The llama options, the ollama think word, and the DSL session are read before the door is opened.
     * The word pool opens the pool door.
     * The family llama-openapi opens the llama door.
     * The family ollama opens the ollama door.
     * Any other word opens the Grok door.
     * Thinking on passes the reasoning ear for that login.
     * A chunk names that login. Another login does not hear it.
     * Thinking off leaves the call unstreamed.
     * Both paths pass the DSL session. This method does not start the walk.
     *
     * @param login The login that owns the walk.
     * @return The door for this walk.
     */
    private GraphDoor graphDoor(String login) {
        String user = vaultUser(login);
        String engine = aetherisPanel == null ? "" : aetherisPanel.graphEngine(user);
        boolean thinking = aetherisPanel != null && aetherisPanel.graphThinking(user);
        GrokCallOptions options = aetherisPanel == null ? null : aetherisPanel.graphCallOptions(user);
        LlamaCppCallOptions llama = aetherisPanel == null ? null : aetherisPanel.graphLlamaOptions(user);
        String ollamaThink = aetherisPanel == null ? "" : aetherisPanel.graphOllamaThink(user);
        final String ear = login;
        DslSession session = graphSession(login);
        final GraphOllamaDoor.Wire ollamaWire = new GraphOllamaDoor.Wire() {
            /**
             * The method sends the seated prompt on the canvas session.
             * A missing notebook throws before a frame is written.
             *
             * @param model The model is the id after the slash.
             * @param prompt The prompt is the seated messages.
             * @param think The think text is the level, the word true, or empty.
             * @param slot The slot receives the cancel future. The value may be null.
             * @param sink The sink hears kind {@code t}. The value may be null.
             * @return The return value is the assistant text.
             * @throws Exception The method throws this exception when the session is closed or the call fails.
             */
            @Override
            String complete(String model, Prompt prompt, String think, GrokLlmService.HttpSlot slot,
                    GrokLlmService.DeltaSink sink) throws Exception {
                if (aetherisPanel == null) {
                    throw new Exception("Aetheris tab needs an AMWP session");
                }
                return aetherisPanel.graphOllama(model, prompt, think, slot, sink);
            }
        };
        if (thinking) {
            return GraphDoors.openSeated(engine, user, true, new GrokLlmService.DeltaSink() {
                /**
                 * The {@code delta} method forwards one reasoning chunk for this login.
                 * A missing notebook returns and does not record the chunk.
                 * A null text, or an empty text, returns and does not record the chunk.
                 * Any other text is handed to {@code graphThought} for this login.
                 * The kind is not read.
                 * The thought is not ended here.
                 *
                 * @param kind The chunk kind. This method does not read it.
                 * @param text The chunk text. Null and empty are ignored.
                 */
                @Override
                public void delta(char kind, String text) {
                    if (aetherisPanel == null || text == null || text.length() == 0) {
                        return;
                    }
                    aetherisPanel.graphThought(ear, text);
                }
            }, new Runnable() {
                /**
                 * The {@code run} method ends the reasoning ear for this login.
                 * A missing notebook returns and leaves the thought open.
                 * Any other call ends the thought for this login.
                 * It does not send another chunk.
                 */
                @Override
                public void run() {
                    if (aetherisPanel != null) {
                        aetherisPanel.graphThoughtEnd(ear);
                    }
                }
            }, options, llama, ollamaThink, session, ollamaWire);
        }
        return GraphDoors.openSeated(engine, user, false, null, null, options, llama, ollamaThink, session,
                ollamaWire);
    }

    /**
     * The method returns the DSL session this graph login already holds.
     * A missing login returns a session that is not stored.
     * The map is read and written under the {@code graphSessions} lock.
     * The first walk for that login opens the session and stores it.
     * A login that already has a session returns that session and does not open another.
     *
     * @param login The login that owns the graph. The value may be empty.
     * @return The session for that login.
     */
    private DslSession graphSession(String login) {
        if (login == null || login.length() == 0) {
            return new DslSession();
        }
        synchronized (graphSessions) {
            DslSession session = graphSessions.get(login);
            if (session == null) {
                session = new DslSession();
                graphSessions.put(login, session);
            }
            return session;
        }
    }

    /**
     * The {@code vaultUser} method returns the vault name for one graph login.
     * A seated graph returns the conversation stored on that model.
     * A blank conversation falls through.
     * A missing pane returns the sanitized name of the login.
     * A missing notebook, or a null login, returns an empty string and does not call the notebook.
     *
     * @param login The login that owns the graph.
     * @return The vault name, or an empty string.
     */
    private String vaultUser(String login) {
        GraphPane pane = GraphDesk.held(login);
        if (pane != null && pane.model() != null && pane.model().conversation() instanceof String) {
            String name = ((String) pane.model().conversation()).trim();
            if (name.length() > 0) {
                return name;
            }
        }
        if (aetherisPanel == null || login == null) {
            return "";
        }
        return aetherisPanel.vaultName(login);
    }

    /**
     * The {@code graphCanvas} method loads the graph for the canvas that just gained focus.
     * It calls {@link #armGraphLoad} with that canvas id.
     * The load is armed off this turn.
     * This call does not build the pane and does not borrow the vault.
     *
     * @param canvasId The canvas id the vault already stores.
     */
    @Override
    public void graphCanvas(String canvasId) {
        armGraphLoad(canvasId);
    }

    /**
     * The method zeros the focused login graph for one canvas.
     * The desk vacates that graph and arms a fresh turn, then each later turn.
     * A missing login closes the fallback connection.
     * A null fallback on that path is left alone and the method returns.
     * A close that throws is ignored.
     * That path does not call {@code GraphDesk.zero}.
     * A present login passes the canvas and the fallback to {@code GraphDesk.zero} and does not close the fallback here.
     *
     * @param canvasId The canvas whose graph goes.
     * @param fallback A vault connection for an unseated graph, or null.
     */
    @Override
    public void graphZero(String canvasId, Connection fallback) {
        String username = liveUserName(focused);
        if (username == null || username.isEmpty()) {
            if (fallback != null) {
                try {
                    fallback.close();
                } catch (SQLException ex) {
                    // the pool takes the connection back on a later borrow
                }
            }
            return;
        }
        GraphDesk.zero(username, canvasId, fallback);
    }

    /**
     * The method folds one sealed turn into the enabled graph.
     * A missing notebook returns and does not ask.
     * A null properties store returns and does not ask.
     * Enable Graph off returns and does not ask.
     * An empty live username returns and does not ask.
     * A vault that is not this login returns and does not ask.
     * {@code GraphDesk.sealPosted} receives this login waiting ids, turns, and door.
     * A cleared canvas keeps the fresh walk.
     * A settled graph asks for the newest turn.
     * An empty graph walks opening fresh from the first turn.
     */
    @Override
    public void graphSealed() {
        if (aetherisPanel == null || properties == null || !properties.isGraphEnabled()) {
            return;
        }
        String username = liveUserName(focused);
        if (username == null || username.isEmpty()) {
            return;
        }
        String open = aetherisPanel.openUsername();
        if (open == null || !open.equals(aetherisPanel.vaultName(username))) {
            return;
        }
        final String name = username;
        GraphDesk.sealPosted(name, new GraphDesk.Sealed() {
            /**
             * The {@code waitingIds} method returns the notebook turn ids for the seal.
             * It calls {@code graphTurnIds}.
             * It does not seal the turn and does not build a door.
             *
             * @return The waiting turn ids.
             */
            @Override
            public List<String> waitingIds() {
                return aetherisPanel.graphTurnIds();
            }

            /**
             * The {@code turns} method returns the notebook turns for the seal.
             * It calls {@code graphTurns}.
             * It does not seal the turn and does not build a door.
             *
             * @return The turns.
             */
            @Override
            public List<GraphTurn> turns() {
                return aetherisPanel.graphTurns();
            }

            /**
             * The {@code door} method returns the door for the login captured for this seal.
             * It calls {@link #graphDoor} with that login.
             * It does not seal the turn.
             *
             * @return The door for that login.
             */
            @Override
            public GraphDoor door() {
                return graphDoor(name);
            }
        });
    }

    /**
     * The method asks once when the mood tokens changed.
     * A missing notebook returns and does not ask.
     * A null properties store returns and does not ask.
     * Enable Graph off returns and does not ask.
     * An empty live username returns and does not ask.
     * A vault that is not this login returns and does not ask.
     * {@code GraphDesk.mapMood} is called with the notebook turns and this login door.
     * The model seat already happened. This call does not reload the graph.
     */
    @Override
    public void graphMood() {
        if (aetherisPanel == null || properties == null || !properties.isGraphEnabled()) {
            return;
        }
        String username = liveUserName(focused);
        if (username == null || username.isEmpty()) {
            return;
        }
        String open = aetherisPanel.openUsername();
        if (open == null || !open.equals(aetherisPanel.vaultName(username))) {
            return;
        }
        GraphDesk.mapMood(username, aetherisPanel.graphTurns(), graphDoor(username));
    }

    /**
     * The method disables each intent anchored to a removed card.
     * The ask does not run.
     * A null canvas id returns and does not disable.
     * An empty name list returns.
     * A null name list returns.
     * An empty live username returns and does not disable.
     * {@code GraphDesk.disable} is called for any other login.
     * A graph that is not seated for this canvas keeps the stored act.
     *
     * @param canvasId The canvas that owned the removed cards.
     * @param names The intent names those cards anchored.
     */
    @Override
    public void graphDisabled(String canvasId, List<String> names) {
        if (canvasId == null || names == null || names.isEmpty()) {
            return;
        }
        String username = liveUserName(focused);
        if (username == null || username.isEmpty()) {
            return;
        }
        GraphDesk.disable(username, canvasId, names);
    }

    /**
     * The {@code productWord} method names the stored product tab for one index.
     * Index {@code 1} is Aetheris.
     * Index {@code 2} is Graph.
     * Any other index is SSH.
     * The window is not read and the stored word is not written.
     *
     * @param index The selected product tab.
     * @return The stored word.
     */
    private String productWord(int index) {
        if (index == 1) {
            return SshClientProperties.PRODUCT_TAB_AETHERIS;
        }
        if (index == 2) {
            return SshClientProperties.PRODUCT_TAB_GRAPH;
        }
        return SshClientProperties.PRODUCT_TAB_SSH;
    }

    /**
     * The {@code confirmAndExit} method asks before closing.
     * The question is {@code Exit the SSH client?}.
     * The title is {@code Confirm exit}.
     * Any answer other than yes returns immediately.
     * A yes answer calls {@link #beginLeave}.
     * A failure of the question also calls {@link #beginLeave}.
     */
    private void confirmAndExit() {
        try {
            int result = JOptionPane.showConfirmDialog(
                this,
                "Exit the SSH client?",
                "Confirm exit",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE);
            if (result != JOptionPane.YES_OPTION) {
                return;
            }
        } catch (Throwable ex) {
            beginLeave();
            return;
        }
        beginLeave();
    }

    /**
     * The {@code beginLeave} method starts the exit.
     * A close that has already started returns immediately.
     * The Exiting App modal uses the panel colors and the orange ink.
     * A failure to build that modal still starts the leave.
     * The store and the close run on the {@code aetheris-exit} thread.
     * That thread calls {@link #persistAndLeave}.
     * The modal stays up until the process ends.
     * A failure to show the modal still leaves the worker running.
     */
    private void beginLeave() {
        if (leaving) {
            return;
        }
        leaving = true;
        JDialog exiting = null;
        try {
            exiting = ExitingApp.dialog(
                this,
                theme.getPanelBackground(),
                theme.getPanelForeground(),
                new Color(0xFF6600));
        } catch (RuntimeException ex) {
            exiting = null;
        }
        Thread worker = new Thread(this::persistAndLeave, "aetheris-exit");
        worker.setDaemon(true);
        worker.start();
        if (exiting == null) {
            return;
        }
        try {
            exiting.setVisible(true);
        } catch (RuntimeException ex) {
            // the leave still finishes
        }
    }

    /**
     * The method stores the client and then ends the process.
     * The frame read runs on the event thread.
     * That read is {@link #captureForLeave}.
     * An interrupt while waiting for the event thread marks this thread and the exit continues.
     * A failure of that read is ignored and the exit continues.
     * {@code GraphDoors.release} runs on this thread.
     * The notebook worker is shut down on this thread.
     * Each live connector closes on this thread.
     * A failure of the release, the shutdown, or a connector close is ignored and the exit continues.
     * The widgets and the frame close on the event thread.
     * That close is {@link #finishLeave}.
     * Both methods are already loaded with this class.
     * A failure inside {@link #finishLeave} calls {@code System.exit} with zero.
     * {@code System.exit} is called with zero.
     */
    private void persistAndLeave() {
        final java.util.ArrayList<TerminalSession> held = new java.util.ArrayList<TerminalSession>();
        try {
            SwingUtilities.invokeAndWait(() -> captureForLeave(held));
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        } catch (java.lang.reflect.InvocationTargetException ex) {
            // the exit still finishes
        }
        try {
            GraphDoors.release();
        } catch (RuntimeException ex) {
            // the exit still finishes
        }
        try {
            aetherisWorker.shutdown();
        } catch (RuntimeException ex) {
            // the exit still finishes
        }
        for (int i = 0; i < held.size(); i++) {
            try {
                held.get(i).getController().disconnectAndWait();
            } catch (RuntimeException ex) {
                // the exit still finishes
            }
        }
        try {
            SwingUtilities.invokeAndWait(() -> finishLeave(held));
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        } catch (java.lang.reflect.InvocationTargetException ex) {
            System.exit(0);
        }
    }

    /**
     * The method reads the frame on the event thread.
     * Product-tab writes from the listener are suppressed and left suppressed.
     * The product tab is stored only when neither the Aetheris return nor the Graph return is armed.
     * An armed return leaves the stored product word unchanged.
     * Both return flags are cleared.
     * The graph view and the frame seat are stored.
     * The connection fields are stored.
     * The vault closes.
     * Each live session is copied into {@code held}.
     * The session list on the window is not removed.
     *
     * @param held the sessions that still need a close
     */
    private void captureForLeave(java.util.ArrayList<TerminalSession> held) {
        suppressProductTabWrite = true;
        if (!restoreAetheris && !restoreGraph) {
            properties.setProductTab(productWord(productTabs.getSelectedIndex()));
        }
        restoreAetheris = false;
        restoreGraph = false;
        persistGraphView();
        saveFrameState();
        connectionPanel.persistConnectionFields();
        aetherisPanel.closeVault();
        held.addAll(sessions);
    }

    /**
     * The method closes the widgets and the frame on the event thread.
     * Each held session releases its thought and then disposes.
     * This frame is disposed after those sessions.
     * {@code System.exit} is called with zero.
     * A session that was not copied into {@code held} is not disposed here.
     *
     * @param held the sessions copied by {@link #captureForLeave}
     */
    private void finishLeave(java.util.ArrayList<TerminalSession> held) {
        for (int i = 0; i < held.size(); i++) {
            releaseSessionThought(held.get(i));
            held.get(i).dispose();
        }
        dispose();
        System.exit(0);
    }

    /**
     * The {@code requireFocused} method returns the focused pane.
     * A null focus selects the first session.
     * A focus that is no longer in the list selects the first session.
     *
     * @return The focused session.
     */
    private TerminalSession requireFocused() {
        if (focused == null || !sessions.contains(focused)) {
            focused = sessions.get(0);
        }
        return focused;
    }

    /**
     * The {@code selectSession} method points the window at one pane.
     * A null session returns immediately.
     * A session that is not in the list returns immediately.
     * A switch posts an SSH edit.
     * The connection bar follows the pane state.
     * Close Pane is enabled when more than one pane exists.
     * A last request copies the remote server, the port, the username, and the password onto the bar.
     *
     * A connected pane remembers that link.
     * A switch onto a connected pane applies {@link FoldingPanel.Beat#CONNECTED}.
     * A connecting pane sets the link word to {@code Connecting}.
     * A connecting pane does not seat the graph.
     * A connected pane arms the graph load and does not seat the graph.
     * Any other state sets the status to disconnected and applies {@link FoldingPanel.Beat#DISCONNECTED}.
     * The focused user, the Aetheris users, and the pane outline are refreshed.
     * A connected pane asks the notebook for session tokens.
     *
     * @param session The selected pane.
     */
    private void selectSession(TerminalSession session) {
        if (session == null || !sessions.contains(session)) {
            return;
        }
        boolean switched = focused != session;
        focused = session;
        if (switched) {
            offerSshEdit(session);
        }
        connectionPanel.applyConnectionState(session.getState());
        connectionPanel.setClosePaneEnabled(sessions.size() > 1);
        SshSessionController.ConnectRequest last = session.getLastRequest();
        if (last != null) {
            connectionPanel.setHost(last.getHost());
            connectionPanel.setPort(last.getPort());
            connectionPanel.setUsername(last.getUsername());
            connectionPanel.setPassword(last.getPassword());
        }
        connectionPanel.noteLiveUser(liveUserName(session));
        refreshAetherisTab();
        syncAetherisVault(session);
        if (session.getState() == SshConnectionState.CONNECTED) {
            SshSessionController.ConnectRequest held = session.getLastRequest();
            if (held != null) {
                rememberConnected(held.getHost(), held.getPort());
            } else {
                linkWord = "Connected";
                paintFrameStatus();
            }
            if (switched) {
                foldingPanel.apply(FoldingPanel.Beat.CONNECTED);
            }
        } else if (session.getState() == SshConnectionState.CONNECTING) {
            linkWord = "Connecting";
            paintFrameStatus();
        } else {
            setStatusDisconnected();
            foldingPanel.apply(FoldingPanel.Beat.DISCONNECTED);
        }
        refreshFocusedUser();
        refreshAetherisUsers();
        markPaneFocus(session);
        if (aetherisPanel != null && session.getState() == SshConnectionState.CONNECTED) {
            // One ask when this username's mux is up.
            aetherisPanel.requestSessionTokens();
            askPaneEngine(session);
        }
        if (seatsOnThisPass(session.getState())) {
            seatGraph();
        }
        // A connected pass does not build the pane and does not start the read.
        seatFocusedThink();
    }

    /**
     * The method reports whether this pass seats the graph.
     * A connecting pass does not seat the graph.
     * A connected pass does not seat the graph and does not arm the load.
     * The vault-shown event arms the tab after the open returns.
     * A disconnected pass seats the graph. That seat clears the tab.
     *
     * @param state The state is the pane state on this pass.
     * @return The return value is true only while the pane is disconnected.
     */
    static boolean seatsOnThisPass(SshConnectionState state) {
        return state == SshConnectionState.DISCONNECTED;
    }

    /**
     * The method arms the graph tab off this turn.
     * It calls {@link #armGraphLoad} with a null canvas id.
     * Enable Graph off returns.
     * A missing graph host returns.
     * An empty live username returns.
     * The later turn posts the build and returns.
     * That turn does not build the pane.
     * That turn does not run during the handshake.
     */
    private void armGraphLoad() {
        armGraphLoad(null);
    }

    /**
     * The method arms one graph load for one canvas.
     * A missing graph host, a null properties store, or Enable Graph off returns and does not schedule a turn.
     * An empty live username returns and does not schedule a turn.
     * The epoch and the live username are captured.
     * The caller returns after the later turn is scheduled.
     * A disconnect before that turn drops the load.
     * A later turn whose epoch changed returns and does not seat the canvas.
     * A later turn whose live username changed returns and does not seat the canvas.
     * The Graph tab is selected after the picture is posted.
     * That select is armed only when the Graph return is still set, and only for this epoch.
     * {@link #seatGraphCanvas} runs on that later turn.
     * A null canvas id reads the canvas the notebook has focused.
     *
     * @param canvasId The canvas id, or null to read the focused canvas.
     */
    private void armGraphLoad(final String canvasId) {
        if (graphHost == null || properties == null || !properties.isGraphEnabled()) {
            return;
        }
        final String username = liveUserName(focused);
        if (username == null || username.isEmpty()) {
            return;
        }
        final int token = graphEpoch;
        SwingUtilities.invokeLater(new Runnable() {
            /**
             * The {@code run} method seats the graph on a later event-thread turn.
             * An epoch that changed returns and does not seat the canvas.
             * A live username that is missing or no longer the captured login returns and does not seat the canvas.
             * When the Graph return is set, the next posted picture is asked to reveal the Graph tab.
             * When the Graph return is clear, that reveal is not armed.
             * {@link #seatGraphCanvas} runs with the captured canvas id.
             * This turn does not borrow the vault.
             */
            @Override
            public void run() {
                if (token != graphEpoch) {
                    return;
                }
                String live = liveUserName(focused);
                if (live == null || !live.equals(username)) {
                    return;
                }
                if (restoreGraph) {
                    GraphDesk.afterNextPost(username, new Runnable() {
                        /**
                         * The {@code run} method reveals the Graph tab after the picture is posted.
                         * An epoch that changed returns and leaves the selected tab.
                         * A Graph return that was cleared returns and leaves the selected tab.
                         * Any other call calls {@link #revealArmedGraph}.
                         * It does not read the vault and does not place the picture.
                         */
                        @Override
                        public void run() {
                            if (token != graphEpoch || !restoreGraph) {
                                return;
                            }
                            revealArmedGraph();
                        }
                    });
                }
                seatGraphCanvas(canvasId);
            }
        });
    }

    /**
     * The method posts the graph read for a later event-thread turn.
     * The shell turn returns first.
     * A click already queued runs before the read starts.
     * A null read returns and posts nothing.
     *
     * @param read The read starts {@code graph-load} and returns.
     */
    static void postGraphRead(final Runnable read) {
        if (read == null) {
            return;
        }
        SwingUtilities.invokeLater(read);
    }

    /**
     * The method starts one graph load and returns.
     * The worker is named {@code graph-load}.
     * The thread is a daemon.
     * A null load returns and starts nothing.
     * The caller does not wait.
     *
     * @param load The load borrows the vault and seats the canvas.
     */
    static void openGraphLoad(Runnable load) {
        if (load == null) {
            return;
        }
        Thread worker = new Thread(load, "graph-load");
        worker.setDaemon(true);
        worker.start();
    }

    /**
     * The method reports whether Graph waits for the posted picture.
     * Index {@code 2} waits.
     * Any other index is selected on the handshake turn.
     * This method returns true only when the index is 2.
     * This method does not select a tab.
     *
     * @param tabIndex The tab the stored product word chose.
     * @return The return value is true when the tab is Graph.
     */
    static boolean graphSelectWaits(int tabIndex) {
        return tabIndex == 2;
    }

    /**
     * The method selects the Graph tab after the picture is posted.
     * A missing tab returns.
     * A disabled tab returns.
     * Those returns leave the Graph flag armed.
     * The Graph return is cleared before the selected-index check.
     * A tab that is already selected returns.
     * That return does not select again.
     * Any other call suppresses the product-tab listener, selects Graph, and then allows product-tab writes again.
     * The select does not store the product tab.
     * This turn does not read the vault and does not place the picture.
     */
    private void revealArmedGraph() {
        if (productTabs == null || productTabs.getTabCount() < 3 || !productTabs.isEnabledAt(2)) {
            return;
        }
        restoreGraph = false;
        if (productTabs.getSelectedIndex() == 2) {
            return;
        }
        suppressProductTabWrite = true;
        productTabs.setSelectedIndex(2);
        suppressProductTabWrite = false;
    }

    /**
     * The method seats the focused SSH pane spinner.
     * A missing bar clears nothing.
     * A missing pane, or a pane without a panel, clears the SSH spinner and returns.
     * Any other call seats that pane think cluster.
     * The selected product tab is not read.
     */
    private void seatFocusedThink() {
        if (foldingPanel == null) {
            return;
        }
        if (focused == null || focused.getPanel() == null) {
            foldingPanel.seatSsh(null);
            return;
        }
        foldingPanel.seatSsh(focused.getPanel().thinkCluster());
    }

    /**
     * The {@code sshPaneEngine} method returns the focused pane's selected model.
     * A missing pane returns an empty string. The strip then prints {@code ollama}.
     * A canvas cell is not this word.
     *
     * @return The model word stored on the focused pane, or an empty string.
     */
    private String sshPaneEngine() {
        if (focused == null) {
            return "";
        }
        return focused.engineLabel();
    }

    /**
     * The {@code askPaneEngine} method asks one connected pane for the model saved on its shell.
     * A pane that was already asked returns. A pane that is not connected returns.
     * A missing connector, or a connector that is not AMWP, returns.
     * The ask does not open Model Config.
     *
     * @param session The pane to ask.
     */
    private void askPaneEngine(TerminalSession session) {
        if (session == null || aetherisPanel == null || session.engineAsked()) {
            return;
        }
        if (session.getState() != SshConnectionState.CONNECTED) {
            return;
        }
        SshTtyConnector connector = session.getLiveConnector();
        if (connector == null || !connector.isAmwp()) {
            return;
        }
        session.markEngineAsked();
        aetherisPanel.requestPaneEngine(connector);
    }

    /**
     * The {@code markPaneFocus} method draws the focus outline.
     * More than one pane lights the focused pane.
     * A single pane clears every outline.
     *
     *
     * @param session The focused pane.
     */
    private void markPaneFocus(TerminalSession session) {
        boolean several = sessions.size() > 1;
        for (int i = 0; i < sessions.size(); i++) {
            TerminalSession each = sessions.get(i);
            boolean on = several && each == session;
            each.getPanel().seatPaneFocus(on);
        }
    }

    /**
     * The {@code installPaneClickTracker} method selects a pane when its terminal is pressed.
     */
    private void installPaneClickTracker() {
        /**
         * The listener selects the pane under a mouse press.
         * An event that is not a mouse press returns immediately.
         * A missing component returns immediately.
         * A press that is not inside a terminal pane returns immediately.
         * A press on the already focused pane returns immediately.
         * Any other pane is selected on the Swing thread.
         */
        Toolkit.getDefaultToolkit().addAWTEventListener(new AWTEventListener() {
            @Override
            public void eventDispatched(AWTEvent event) {
                if (event.getID() != MouseEvent.MOUSE_PRESSED) {
                    return;
                }
                if (!(event instanceof MouseEvent)) {
                    return;
                }
                MouseEvent mouse = (MouseEvent) event;
                Component source = mouse.getComponent();
                if (source == null) {
                    return;
                }
                TerminalSession hit = sessionContaining(source);
                if (hit == null || hit == focused) {
                    return;
                }
                final TerminalSession chosen = hit;
                /**
                 * The runnable selects the pane that was pressed.
                 */
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        selectSession(chosen);
                    }
                });
            }
        }, AWTEvent.MOUSE_EVENT_MASK);
    }

    /**
     * The {@code sessionForFocus} method finds the pane that owns the keyboard focus.
     * The search starts at the focus owner and climbs through parents.
     * A component that is a terminal panel, or lies inside one, returns that session.
     * A search that finds none returns null.
     *
     * @return The session under keyboard focus, or null.
     */
    private TerminalSession sessionForFocus() {
        Component c = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
        while (c != null) {
            for (int i = 0; i < sessions.size(); i++) {
                if (c == sessions.get(i).getPanel() || isChildOf(c, sessions.get(i).getPanel())) {
                    return sessions.get(i);
                }
            }
            c = c.getParent();
        }
        return null;
    }

    /**
     * The {@code isChildOf} method tests whether a component lies inside another.
     * The search includes the child itself.
     * A null child returns false.
     *
     * @param child The node to test.
     * @param parent The ancestor to find.
     * @return True when the child is the parent or lies under it.
     */
    private static boolean isChildOf(Component child, Component parent) {
        Component c = child;
        while (c != null) {
            if (c == parent) {
                return true;
            }
            c = c.getParent();
        }
        return false;
    }

    /**
     * The {@code promptAndSplit} method asks how to split the focused terminal.
     * The choices are {@code Horizontal}, {@code Vertical}, and {@code Cancel}.
     * The title is {@code New Term}.
     * The message is {@code Split the focused terminal:}.
     * The first choice splits side by side.
     * The second choice splits one above the other.
     * Cancel does nothing.
     */
    private void promptAndSplit() {
        Object[] options = new Object[] { "Horizontal", "Vertical", "Cancel" };
        int choice = JOptionPane.showOptionDialog(
                this,
                "Split the focused terminal:",
                "New Term",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.QUESTION_MESSAGE,
                null,
                options,
                options[0]);
        if (choice == 0) {
            splitFocused(true);
        } else if (choice == 1) {
            splitFocused(false);
        } else {
            // Any other choice leaves the terminal unsplit.
        }
    }

    /**
     * The {@code splitFocused} method splits the focused pane.
     * A pane with no parent returns immediately.
     * The new pane uses the current font size.
     * Import callbacks are wired on the new pane.
     * The split is marked with {@code ssh.pane.split}.
     * One-touch expansion and continuous layout are on.
     * The resize weight is one half.
     * The old pane stays on the left.
     * The new pane is on the right.
     * The new pane becomes the focus.
     *
     * @param horizontal True for a side-by-side split. False for a vertical split.
     */
    private void splitFocused(boolean horizontal) {
        TerminalSession current = requireFocused();
        SshTerminalPanel oldPanel = current.getPanel();
        Container oldParent = oldPanel.getParent();
        if (oldParent == null) {
            return;
        }
        int slot = childSlot(oldParent, oldPanel);

        TerminalSession created = new TerminalSession(termSettings, theme, this);
        created.getPanel().setFontSize(connectionPanel.getFontSize());
        wireConsoleImport(created);
        sessions.add(created);

        oldParent.remove(oldPanel);

        JSplitPane inner = new JSplitPane(
                horizontal ? JSplitPane.HORIZONTAL_SPLIT : JSplitPane.VERTICAL_SPLIT);
        inner.putClientProperty("ssh.pane.split", Boolean.TRUE);
        theme.applySplitPane(inner);
        inner.setOneTouchExpandable(true);
        inner.setContinuousLayout(true);
        inner.setResizeWeight(0.5);
        inner.setLeftComponent(oldPanel);
        inner.setRightComponent(created.getPanel());
        putChild(oldParent, inner, slot);
        oldParent.invalidate();
        oldParent.validate();
        oldParent.repaint();
        terminalHost.revalidate();
        terminalHost.repaint();

        selectSession(created);
        final JSplitPane split = inner;
        final boolean sideBySide = horizontal;
        final SshTerminalPanel newPanel = created.getPanel();
        /**
         * The runnable centers the new divider.
         * A span above 32 pixels puts the divider at half that span.
         * The new pane then takes terminal focus.
         */
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                int span = sideBySide ? split.getWidth() : split.getHeight();
                if (span > 32) {
                    split.setDividerLocation(span / 2);
                }
                split.revalidate();
                split.repaint();
                newPanel.requestTerminalFocus();
            }
        });
    }

    /**
     * The method drops the thinking pane bound to {@code session}.
     * The call is the end of that SSH session.
     * Close on the strip does not call this method.
     * A null session returns without a change.
     * A missing panel returns without a change.
     * The strip object stays on the panel until the panel is disposed.
     * A later reply on a living pane does not call this method.
     *
     * @param session the SSH session that is closing
     */
    private void releaseSessionThought(TerminalSession session) { // @aa-sdd PK-1456 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
        if (session == null || aetherisPanel == null) {
            return;
        }
        SshTerminalPanel panel = session.getPanel();
        if (panel == null) {
            return;
        }
        panel.quietThought();
        aetherisPanel.thinkPanes().releaseStrip(panel.thoughtPane());
    }

    /**
     * The {@code closeFocusedPane} method closes the focused pane.
     * A single pane returns immediately.
     * A parent that is not a split pane returns immediately.
     * A missing grandparent or sibling returns immediately.
     * The manager drops that pane's thinking strip.
     * The closing pane is disposed and removed from the list.
     * The sibling replaces the split.
     * The remaining pane is selected and takes focus.
     * A sibling that owns no session selects the first session.
     */
    private void closeFocusedPane() { // @aa-sdd PK-1456 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
        if (sessions.size() <= 1) {
            return;
        }
        TerminalSession closing = requireFocused();
        Container splitParent = closing.getPanel().getParent();
        if (!(splitParent instanceof JSplitPane)) {
            return;
        }
        JSplitPane sp = (JSplitPane) splitParent;
        Component sibling = sp.getLeftComponent() == closing.getPanel()
                ? sp.getRightComponent() : sp.getLeftComponent();
        Container grand = sp.getParent();
        if (grand == null || sibling == null) {
            return;
        }
        int slot = childSlot(grand, sp);
        sp.remove(closing.getPanel());
        sp.remove(sibling);
        releaseSessionThought(closing);
        closing.dispose();
        sessions.remove(closing);
        grand.remove(sp);
        putChild(grand, sibling, slot);
        grand.revalidate();
        grand.repaint();
        TerminalSession remaining = sessionOwning(sibling);
        if (remaining == null) {
            remaining = sessions.get(0);
        }
        selectSession(remaining);
        remaining.getPanel().requestTerminalFocus();
    }

    /**
     * The {@code childSlot} method finds where a child sits.
     * The left side of a split returns zero.
     * The right side of a split returns one.
     * Any other child returns two.
     *
     * @param parent The container.
     * @param child The direct child.
     * @return Zero for left, one for right, and two otherwise.
     */
    private static int childSlot(Container parent, Component child) {
        if (parent instanceof JSplitPane) {
            JSplitPane sp = (JSplitPane) parent;
            if (sp.getLeftComponent() == child) {
                return 0;
            }
            if (sp.getRightComponent() == child) {
                return 1;
            }
        }
        return 2;
    }

    /**
     * The {@code putChild} method installs a child.
     * On a split pane, slot zero sets the left component.
     * Any other slot on a split pane sets the right component.
     * A parent that is not a split pane adds the child in the center.
     *
     * @param parent The container.
     * @param child The component to install.
     * @param slot Zero for the left side of a split. Any other value is the right side.
     */
    private static void putChild(Container parent, Component child, int slot) {
        if (parent instanceof JSplitPane) {
            JSplitPane sp = (JSplitPane) parent;
            if (slot == 0) {
                sp.setLeftComponent(child);
            } else {
                sp.setRightComponent(child);
            }
            return;
        }
        parent.add(child, BorderLayout.CENTER);
    }

    /**
     * The {@code sessionOwning} method finds the session inside a node.
     * A panel that is the node, or lies under it, matches.
     * The first match is returned.
     * No match returns null.
     *
     * @param node The split child.
     * @return The session, or null.
     */
    private TerminalSession sessionOwning(Component node) {
        for (int i = 0; i < sessions.size(); i++) {
            if (isChildOf(sessions.get(i).getPanel(), node) || sessions.get(i).getPanel() == node) {
                return sessions.get(i);
            }
        }
        return null;
    }

    /**
     * The {@code sessionContaining} method finds the pane that contains a component.
     * The search climbs from the component through its parents.
     * The first terminal panel on that climb is returned.
     * No panel returns null.
     *
     * @param component A component inside a terminal pane.
     * @return The owning session, or null.
     */
    private TerminalSession sessionContaining(Component component) {
        Component walk = component;
        while (walk != null) {
            for (int i = 0; i < sessions.size(); i++) {
                if (walk == sessions.get(i).getPanel()) {
                    return sessions.get(i);
                }
            }
            walk = walk.getParent();
        }
        return null;
    }

    /**
     * The {@code refreshFocusedUser} method sets the east status name.
     * The name stays empty unless the focused session is connected.
     * The connector must be AMWP.
     * The last request must have a username.
     * That username is shown as the vault name.
     */
    private void refreshFocusedUser() {
        String name = "";
        if (focused != null && focused.getState() == SshConnectionState.CONNECTED) {
            SshTtyConnector connector = focused.getLiveConnector();
            SshSessionController.ConnectRequest last = focused.getLastRequest();
            if (connector != null && connector.isAmwp() && last != null
                    && last.getUsername() != null && last.getUsername().length() > 0) {
                name = aetherisPanel.vaultName(last.getUsername());
            }
        }
        statusUserLabel.setText(name);
    }

    /**
     * The {@code refreshAetherisUsers} method fills the connected-user list.
     * Only connected AMWP panes with a username are included.
     * A repeated vault name is added once.
     * The focused pane's name is the selection.
     * A focus that is not in the list leaves the selection null.
     */
    private void refreshAetherisUsers() {
        ArrayList<String> names = new ArrayList<String>();
        String selected = null;
        for (int i = 0; i < sessions.size(); i++) {
            TerminalSession session = sessions.get(i);
            if (session.getState() != SshConnectionState.CONNECTED) {
                continue;
            }
            SshTtyConnector connector = session.getLiveConnector();
            if (connector == null || !connector.isAmwp()) {
                continue;
            }
            SshSessionController.ConnectRequest last = session.getLastRequest();
            if (last == null || last.getUsername() == null || last.getUsername().length() == 0) {
                continue;
            }
            String name = aetherisPanel.vaultName(last.getUsername());
            if (!names.contains(name)) {
                names.add(name);
            }
            if (session == focused) {
                selected = name;
            }
        }
        aetherisPanel.setConnectedUsers(names, selected);
        GraphDesk.showUsers(names, selected);
    }

    /**
     * The {@code shellViewRows} method returns the stored Aetheris view rows.
     * @return The stored row count.
     */
    @Override
    public int shellViewRows() {
        return properties.getAetherisViewRows();
    }

    /**
     * The {@code shellViewRowsChanged} method stores the Aetheris view rows.
     * @param rows The row count to store.
     */
    @Override
    public void shellViewRowsChanged(int rows) {
        properties.setAetherisViewRows(rows);
    }

    /**
     * The {@code shellWrapColumns} method returns the stored wrap columns.
     * @return The stored column count.
     */
    @Override
    public int shellWrapColumns() {
        return properties.getAetherisWrapColumns();
    }

    /**
     * The {@code shellWrapColumnsChanged} method stores the wrap columns.
     * @param columns The column count to store.
     */
    @Override
    public void shellWrapColumnsChanged(int columns) {
        properties.setAetherisWrapColumns(columns);
    }

    /**
     * The {@code shellInspectorDivider} method returns the stored inspector divider.
     * @return The stored divider, in thousandths.
     */
    @Override
    public int shellInspectorDivider() {
        return properties.getAetherisInspectorDivider();
    }

    /**
     * The {@code shellInspectorDividerChanged} method stores the inspector divider.
     * @param perMille The divider position, in thousandths.
     */
    @Override
    public void shellInspectorDividerChanged(int perMille) {
        properties.setAetherisInspectorDivider(perMille);
    }

    /**
     * The {@code shellInspectorLineChars} method returns the stored inspector line length.
     * @return The stored character count.
     */
    @Override
    public int shellInspectorLineChars() {
        return properties.getAetherisInspectorLineChars();
    }

    /**
     * The {@code shellInspectorLineCharsChanged} method stores the inspector line length.
     * @param count The character count to store.
     */
    @Override
    public void shellInspectorLineCharsChanged(int count) {
        properties.setAetherisInspectorLineChars(count);
    }

    /**
     * The {@code shellPinBarOpen} method returns whether the pin bar is open.
     * @return True when the stored pin bar is open.
     */
    @Override
    public boolean shellPinBarOpen() {
        return properties.getAetherisPinBarOpen();
    }

    /**
     * The {@code shellPinBarOpenChanged} method stores the pin bar.
     * @param open True to leave the pin bar open.
     */
    @Override
    public void shellPinBarOpenChanged(boolean open) {
        properties.setAetherisPinBarOpen(open);
    }

    /**
     * The {@code focusConnectedUser} method selects the pane for one vault user.
     * A null username returns immediately.
     * An empty username returns immediately.
     * The name is passed through the vault name.
     * A focused connected AMWP pane with that vault name is selected and the search stops.
     * Otherwise the first other connected AMWP pane with that vault name is selected.
     * No match leaves the focus unchanged.
     *
     * @param username The user to focus.
     */
    @Override
    public void focusConnectedUser(String username) {
        if (username == null || username.length() == 0) {
            return;
        }
        String want = aetherisPanel.vaultName(username);
        if (focused != null && focused.getState() == SshConnectionState.CONNECTED) {
            SshTtyConnector connector = focused.getLiveConnector();
            SshSessionController.ConnectRequest last = focused.getLastRequest();
            if (connector != null && connector.isAmwp() && last != null
                    && want.equals(aetherisPanel.vaultName(last.getUsername()))) {
                selectSession(focused);
                return;
            }
        }
        for (int i = 0; i < sessions.size(); i++) {
            TerminalSession session = sessions.get(i);
            if (session.getState() != SshConnectionState.CONNECTED) {
                continue;
            }
            SshTtyConnector connector = session.getLiveConnector();
            if (connector == null || !connector.isAmwp()) {
                continue;
            }
            SshSessionController.ConnectRequest last = session.getLastRequest();
            if (last == null) {
                continue;
            }
            if (want.equals(aetherisPanel.vaultName(last.getUsername()))) {
                selectSession(session);
                return;
            }
        }
    }

    /**
     * The {@code chooseRememberedFile} method opens the remembered file dialog.
     * A stored directory is used when it is a directory.
     * Approve records the selected file.
     * Cancel records no file.
     * A dialog rectangle with a positive width and height is stored.
     * An approved file stores its parent directory when that parent is a directory.
     * The dialog is disposed.
     * A cancel, or a null file, returns null.
     *
     * @param parent The component that owns the dialog.
     * @return The selected file, or null.
     */
    @Override
    public File chooseRememberedFile(Component parent) {
        return openRememberedFile(parent, false, false);
    }

    /**
     * The {@code chooseAetherisExport} method opens the canvas export dialog.
     * The {@code .aetheris} filter is the selected type.
     * A bare approved name gains {@code .aetheris}.
     * A name that already states an extension stays.
     *
     * @param parent The component that owns the dialog.
     * @return The file the export writes, or null.
     */
    @Override
    public File chooseAetherisExport(Component parent) {
        return openRememberedFile(parent, true, true);
    }

    /**
     * The {@code chooseAetherisImport} method opens the canvas import dialog.
     * The {@code .aetheris} filter is the selected type.
     * The approved name stays as the operator chose it.
     *
     * @param parent The component that owns the dialog.
     * @return The selected file, or null.
     */
    @Override
    public File chooseAetherisImport(Component parent) {
        return openRememberedFile(parent, true, false);
    }

    /**
     * The {@code openRememberedFile} method opens the remembered file dialog.
     * A stored directory is used when it is a directory.
     * When {@code aetherisFilter} is true, the {@code .aetheris} type is selected and All Files stays available.
     * Approve records the selected file.
     * Cancel records no file.
     * A dialog rectangle with a positive width and height is stored.
     * An approved file stores its parent directory when that parent is a directory.
     * When {@code appendAetheris} is true, a bare name gains {@code .aetheris}.
     * The dialog is disposed.
     * A cancel, or a null file, returns null.
     *
     * @param parent The component that owns the dialog.
     * @param aetherisFilter True when the {@code .aetheris} type is the selected filter.
     * @param appendAetheris True when a bare name gains {@code .aetheris}.
     * @return The selected file, or null.
     */
    private File openRememberedFile(Component parent, boolean aetherisFilter, boolean appendAetheris) {
        final RememberedChooser chooser = new RememberedChooser();
        if (aetherisFilter) {
            chooser.setAcceptAllFileFilterUsed(true);
            chooser.setFileFilter(new FileNameExtensionFilter("Aetheris files (*.aetheris)", "aetheris"));
        }
        String dirPath = properties.getChooserDirectory();
        if (dirPath != null && dirPath.length() > 0) {
            File dir = new File(dirPath);
            if (dir.isDirectory()) {
                chooser.setCurrentDirectory(dir);
            }
        }
        final JDialog dialog = chooser.openDialog(parent);
        final boolean[] approved = new boolean[1];
        /**
         * The listener closes the file dialog.
         * Approve sets the accepted flag.
         * Cancel clears the accepted flag.
         * The dialog is hidden either way.
         */
        chooser.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (JFileChooser.APPROVE_SELECTION.equals(e.getActionCommand())) {
                    approved[0] = true;
                } else if (JFileChooser.CANCEL_SELECTION.equals(e.getActionCommand())) {
                    approved[0] = false;
                } else {
                    // Any other command leaves the accepted flag clear.
                }
                dialog.setVisible(false);
            }
        });
        Rectangle saved = properties.getChooserBounds();
        if (chooserBoundsUsable(saved)) {
            dialog.setBounds(saved);
        }
        dialog.setVisible(true);
        Rectangle bounds = dialog.getBounds();
        if (bounds != null && bounds.width > 0 && bounds.height > 0) {
            properties.setChooserBounds(bounds);
        }
        File selected = null;
        if (approved[0]) {
            selected = chooser.getSelectedFile();
            if (selected != null) {
                File folder = selected.getParentFile();
                if (folder != null && folder.isDirectory()) {
                    properties.setChooserDirectory(folder.getAbsolutePath());
                }
            }
        }
        dialog.dispose();
        if (!approved[0] || selected == null) {
            return null;
        }
        if (appendAetheris) {
            return AetherisFileName.withExportExtension(selected);
        }
        return selected;
    }

    /**
     * The {@code RememberedChooser} opens a file dialog.
     * {@code JFileChooser.createDialog} is protected, so this subclass calls it.
     */
    private static final class RememberedChooser extends JFileChooser {
        /**
         * The {@code openDialog} method creates the file dialog.
         *
         * @param parent The component that owns the dialog.
         * @return The dialog.
         */
        private JDialog openDialog(Component parent) {
            return createDialog(parent);
        }
    }

    /**
     * The {@code chooserBoundsUsable} method tests a saved file-dialog rectangle.
     * A null rectangle returns false.
     * A width below 240 returns false.
     * A height below 180 returns false.
     * A rectangle that intersects any screen returns true.
     *
     * @param box The saved dialog rectangle.
     * @return True when the rectangle meets a screen and the minimum size.
     */
    private boolean chooserBoundsUsable(Rectangle box) {
        if (box == null || box.width < 240 || box.height < 180) {
            return false;
        }
        GraphicsDevice[] devices = GraphicsEnvironment.getLocalGraphicsEnvironment().getScreenDevices();
        for (int i = 0; i < devices.length; i++) {
            Rectangle screen = devices[i].getDefaultConfiguration().getBounds();
            if (screen != null && screen.intersects(box)) {
                return true;
            }
        }
        return false;
    }

    /**
     * The {@code focusedAmwpConnector} method returns the focused AMWP connector.
     * A missing focus returns null.
     * A missing connector returns null.
     * A connector that is not AMWP returns null.
     *
     * @return The live AMWP connector, or null.
     */
    @Override
    public SshTtyConnector focusedAmwpConnector() {
        TerminalSession session = focused;
        if (session == null) {
            return null;
        }
        SshTtyConnector connector = session.getLiveConnector();
        if (connector == null || !connector.isAmwp()) {
            return null;
        }
        return connector;
    }

    /**
     * The {@code aetherisStatus} method stores the Aetheris status line.
     * A null text returns immediately.
     * The status line is repainted.
     *
     * @param text The status line.
     */
    @Override
    public void aetherisStatus(String text) {
        if (text == null) {
            return;
        }
        aetherisStatusText = text;
        paintFrameStatus();
    }

    /**
     * The {@code aetherisVaultShown} method finishes opening a vault.
     * A missing focus returns immediately.
     * A focus that is not connected returns immediately.
     * A username that is not the open username returns immediately.
     * A last request that is not that open user returns immediately.
     * An AMWP connector is aimed at the username.
     * Pending work for that username is applied.
     * The run for that username is shown.
     *
     * @param username The vault that was shown.
     */
    @Override
    public void aetherisVaultShown(String username) {
        if (focused == null || focused.getState() != SshConnectionState.CONNECTED) {
            return;
        }
        if (username == null || !username.equals(aetherisPanel.openUsername())) {
            return;
        }
        SshSessionController.ConnectRequest last = focused.getLastRequest();
        if (last == null || !aetherisPanel.isOpenUser(last.getUsername())) {
            return;
        }
        SshTtyConnector connector = focused.getLiveConnector();
        if (connector != null && connector.isAmwp()) {
            aimAetherisListener(connector, username);
        }
        aetherisPanel.applyPending(username);
        aetherisPanel.showRunFor(username);
        armGraphLoad();
        paintFrameStatus();
    }

    /**
     * The {@code focusedVaultUser} method returns the focused vault name.
     * A missing focus returns an empty string.
     * A missing last request, or a null username, returns an empty string.
     *
     * @return The vault name, or an empty string.
     */
    @Override
    public String focusedVaultUser() {
        if (focused == null) {
            return "";
        }
        SshSessionController.ConnectRequest last = focused.getLastRequest();
        if (last == null || last.getUsername() == null) {
            return "";
        }
        return aetherisPanel.vaultName(last.getUsername());
    }

    /**
     * The {@code terminalSelection} method returns the focused highlight.
     * A missing pane or panel returns an empty string.
     *
     * @return The selected text, or an empty string.
     */
    @Override
    public String terminalSelection() {
        if (focused == null || focused.getPanel() == null) {
            return "";
        }
        return focused.getPanel().selectedText();
    }

    /**
     * The {@code terminalLastLine} method returns the last screen line of the focused pane.
     * A missing pane or panel returns an empty string.
     *
     * @return The last screen line, or an empty string.
     */
    @Override
    public String terminalLastLine() {
        if (focused == null || focused.getPanel() == null) {
            return "";
        }
        return focused.getPanel().lastScreenLine();
    }

    /**
     * The {@code confirmPtyWrite} method asks before writing a cell to the terminal.
     * The title is {@code Terminal}.
     * The message starts with {@code Write this cell to the terminal?}.
     * A null preview adds an empty line.
     * OK returns true.
     * Cancel returns false.
     *
     * @param parent The component that owns the dialog.
     * @param preview The cell text shown under the question.
     * @return True when the user presses OK.
     */
    @Override
    public boolean confirmPtyWrite(Component parent, String preview) {
        int choice = JOptionPane.showConfirmDialog(
                parent,
                "Write this cell to the terminal?\n" + (preview == null ? "" : preview),
                "Terminal",
                JOptionPane.OK_CANCEL_OPTION);
        return choice == JOptionPane.OK_OPTION;
    }

    /**
     * The {@code writeUndoChord} method sends the undo byte.
     * The byte is {@code 0x1A}.
     * A failure is ignored.
     *
     // @aa-sdd PK-1163 docs/specs/java/org/casserole/edit/edit.spec.md
     */
    private void writeUndoChord() {
        try {
            writePty(new byte[] { 0x1A });
        } catch (IOException ignored) {
            // a quiet terminal has no line to undo
        }
    }

    /**
     * The {@code writeRedoChord} method sends the redo sequence.
     * The bytes are escape, {@code [}, {@code 1}, {@code ;}, {@code 6}, and {@code Z}.
     * A failure is ignored.
     */
    private void writeRedoChord() {
        try {
            writePty(new byte[] { 0x1B, (byte) '[', (byte) '1', (byte) ';', (byte) '6', (byte) 'Z' });
        } catch (IOException ignored) {
            // a quiet terminal has no line to redo
        }
    }

    /**
     * The {@code writePty} method writes bytes to the focused connector.
     * A missing focus throws {@code IOException} with {@code no terminal}.
     * A missing connector throws that same exception.
     *
     * @param bytes The bytes to write.
     * @throws IOException The focused pane has no connector.
     */
    @Override
    public void writePty(byte[] bytes) throws IOException {
        if (focused == null || focused.getLiveConnector() == null) {
            throw new IOException("no terminal");
        }
        focused.getLiveConnector().write(bytes);
    }

    /**
     * The {@code sendTerminalPaste} method sends a paste to the focused pane.
     * A missing focus throws {@code IOException} with {@code no terminal}.
     * A missing connector throws that same exception.
     * The text is normalized.
     * A text longer than {@link #MAX_PASTE_CHARS} throws {@code IOException}.
     * That message starts with {@code Paste exceeds }.
     * Any other text is sent as a paste.
     *
     * @param text The paste text.
     * @throws IOException The pane has no connector, or the paste is too long.
     */
    @Override
    public void sendTerminalPaste(String text) throws IOException {
        if (focused == null || focused.getLiveConnector() == null) {
            throw new IOException("no terminal");
        }
        String normalized = ConsolePaste.normalize(text);
        if (normalized.length() > MAX_PASTE_CHARS) {
            throw new IOException("Paste exceeds " + MAX_PASTE_CHARS + " characters.");
        }
        focused.getController().sendPaste(normalized);
    }

    /**
     * The {@code aimFocusedAmwp} method aims the listener at the focused AMWP pane.
     * A missing connector returns immediately.
     * A missing focus returns immediately.
     * A missing username returns immediately.
     * The vault name is passed to {@link #aimAetherisListener}.
     */
    @Override
    public void aimFocusedAmwp() {
        SshTtyConnector connector = focusedAmwpConnector();
        if (connector == null || focused == null) {
            return;
        }
        SshSessionController.ConnectRequest last = focused.getLastRequest();
        if (last == null || last.getUsername() == null) {
            return;
        }
        aimAetherisListener(connector, aetherisPanel.vaultName(last.getUsername()));
    }

    /**
     * The {@code syncAetherisVault} method loads the vault for a connected pane.
     * A null session returns immediately.
     * A session that is not connected returns immediately.
     * A missing connector, or a connector that is not AMWP, returns immediately.
     * A missing username returns immediately.
     * The listener is aimed at the vault name.
     * The epoch increases by one.
     * An already open vault applies pending work and shows the run.
     * Any other user is bound with the new epoch.
     *
     * @param session The focused pane.
     */
    private void syncAetherisVault(TerminalSession session) {
        if (session == null || session.getState() != SshConnectionState.CONNECTED) {
            return;
        }
        SshTtyConnector connector = session.getLiveConnector();
        if (connector == null || !connector.isAmwp()) {
            return;
        }
        SshSessionController.ConnectRequest last = session.getLastRequest();
        if (last == null || last.getUsername() == null || last.getUsername().length() == 0) {
            return;
        }
        String want = aetherisPanel.vaultName(last.getUsername());
        aimAetherisListener(connector, want);
        aetherisEpoch++;
        if (aetherisPanel.retainIfOpen(want, aetherisEpoch)) {
            aetherisPanel.applyPending(want);
            aetherisPanel.showRunFor(want);
            return;
        }
        aetherisPanel.bindUser(last.getUsername(), aetherisEpoch);
    }

    /**
     * The {@code panelFor} method finds the panel for a connector.
     * A null connector returns null.
     * The first session whose live connector is that object is returned.
     * No match returns null.
     *
     * @param connector The session connector.
     * @return The panel, or null.
     */
    private SshTerminalPanel panelFor(SshTtyConnector connector) {
        TerminalSession session = sessionFor(connector);
        if (session == null) {
            return null;
        }
        return session.getPanel();
    }

    /**
     * The {@code sessionFor} method finds the pane that owns a connector.
     * A null connector returns null.
     * The first session whose live connector is that object is returned.
     * No match returns null.
     *
     * @param connector The session connector.
     * @return The pane, or null.
     */
    private TerminalSession sessionFor(SshTtyConnector connector) {
        if (connector == null) {
            return null;
        }
        for (int i = 0; i < sessions.size(); i++) {
            TerminalSession session = sessions.get(i);
            if (connector == session.getLiveConnector()) {
                return session;
            }
        }
        return null;
    }

    /**
     * The {@code noteGraphEngine} method repaints the thin status strip.
     * It calls {@link #paintFrameStatus}.
     * The Graph tab shows {@link AetherisNotebookPanel#graphEngine}.
     * A canvas status line stays as it is.
     * This method does not read the engine word itself.
     */
    @Override
    public void noteGraphEngine() {
        paintFrameStatus();
    }

    /**
     * The {@code seatFocusedEngine} method stores the selected model on the focused pane.
     * The thin status strip is repainted. A canvas cell is not this word.
     * A missing focus returns immediately. A null word is stored as an empty string.
     *
     * @param label The engine word for the focused SSH pane.
     */
    @Override
    public void seatFocusedEngine(String label) {
        if (focused == null) {
            return;
        }
        focused.seatEngineLabel(label);
        paintFrameStatus();
    }

    /**
     * The {@code focusedEngine} method returns the selected model for the focused SSH pane.
     * A missing pane returns an empty string.
     *
     * @return The engine word, or an empty string.
     */
    @Override
    public String focusedEngine() { // @aa-sdd PK-1418 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
        return sshPaneEngine();
    }

    /**
     * The {@code noteTransferredSession} method recounts the SSH heatbar.
     * The recount follows a canvas copy into the Roux session.
     * A missing pane returns.
     */
    @Override
    public void noteTransferredSession() { // @aa-sdd PK-1418 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
        if (focused == null) {
            return;
        }
        offerSshEdit(focused);
    }

    /**
     * The {@code armConsoleOpen} method arms the next shell-model result from one connector.
     * A result from that connector opens Model Config. A result from any other pane does not.
     *
     * @param connector The focused console that Select model asked. The value may be null.
     */
    @Override
    public void armConsoleOpen(SshTtyConnector connector) {
        synchronized (consoleOpenLock) {
            consoleOpenConnector = connector;
        }
    }

    /**
     * The {@code takeConsoleOpen} method reports whether this connector was armed to open Model Config.
     * A match clears the arm. Any other connector returns false.
     *
     * @param connector The connector that delivered the result.
     * @return True when this result should open Model Config.
     */
    private boolean takeConsoleOpen(SshTtyConnector connector) {
        synchronized (consoleOpenLock) {
            if (connector != null && connector == consoleOpenConnector) {
                consoleOpenConnector = null;
                return true;
            }
            return false;
        }
    }

    /**
     * The {@code clearPaneEngineAsk} method lets a pane ask again after a failed quiet ask.
     * A null connector returns. A pane that does not own the connector returns.
     *
     * @param connector The pane whose ask failed.
     */
    @Override
    public void clearPaneEngineAsk(SshTtyConnector connector) {
        TerminalSession session = sessionFor(connector);
        if (session == null) {
            return;
        }
        session.clearEngineAsked();
    }

    /**
     * The {@code aimAetherisListener} method installs one listener.
     * A null connector returns immediately.
     * A null or empty username returns immediately.
     * A connector that is already aimed returns immediately.
     * A {@link UserFrameListener} is installed.
     * The connector is then recorded.
     *
     * @param connector The live connector.
     * @param username The vault name.
     */
    private void aimAetherisListener(SshTtyConnector connector, String username) {
        if (connector == null || username == null || username.length() == 0) {
            return;
        }
        if (aimedSessions.contains(connector)) {
            return;
        }
        connector.setAmwpListener(new UserFrameListener(username, connector));
        aimedSessions.add(connector);
    }

    /**
     * The {@code aimSession} method aims a pane that just connected.
     * A null session returns immediately.
     * A null connector returns immediately.
     * A connector that is not AMWP returns immediately.
     * A missing username returns immediately.
     * The listener is aimed at the vault name.
     * {@link #relayArmedMoods} runs after that.
     *
     * @param session The pane.
     * @param connector The live connector.
     */
    private void aimSession(TerminalSession session, SshTtyConnector connector) {
        if (session == null || connector == null || !connector.isAmwp()) {
            return;
        }
        SshSessionController.ConnectRequest last = session.getLastRequest();
        if (last == null || last.getUsername() == null || last.getUsername().length() == 0) {
            return;
        }
        aimAetherisListener(connector, aetherisPanel.vaultName(last.getUsername()));
        relayArmedMoods();
    }

    /**
     * The {@code dropSession} method drops a closed connector.
     * A non-null connector is removed from the aimed set.
     * A null session returns immediately.
     * A missing username returns immediately.
     * The notebook is told that the vault session closed.
     *
     * @param session The pane that closed.
     * @param connector The connector captured before it was cleared.
     */
    private void dropSession(TerminalSession session, SshTtyConnector connector) {
        if (connector != null) {
            aimedSessions.remove(connector);
        }
        if (session == null) {
            return;
        }
        SshSessionController.ConnectRequest last = session.getLastRequest();
        if (last == null || last.getUsername() == null) {
            return;
        }
        aetherisPanel.sessionClosed(aetherisPanel.vaultName(last.getUsername()), connector, null);
    }

    /**
     * The {@code refreshAetherisTab} method enables the Aetheris tab for a focused AMWP session.
     * The tab is enabled only when {@link #focusedAmwpConnector} returns a connector.
     * A disabled tab that is selected is switched back to SSH.
     * That switch does not store the product tab.
     * The folded buttons are refreshed when the folding panel exists.
     *
     */
    private void refreshAetherisTab() {
        SshTtyConnector connector = focusedAmwpConnector();
        boolean on = connector != null;
        if (productTabs.getTabCount() > 1) {
            productTabs.setEnabledAt(1, on);
            if (!on && productTabs.getSelectedIndex() == 1) {
                suppressProductTabWrite = true;
                productTabs.setSelectedIndex(0);
                suppressProductTabWrite = false;
            }
        }
        if (foldingPanel != null) {
            foldingPanel.syncPlates();
        }
    }

    /**
     * The open seat for a stored product word.
     * The index is SSH while the connection is still ahead.
     * A stored Aetheris word arms the Aetheris return.
     * A stored Graph word arms the Graph return when Enable Graph is on.
     */
    static final class ProductOpen {
        /** The tab index. SSH is 0. */
        final int index;
        /** True when Connect should select Aetheris. */
        final boolean restoreAetheris;
        /** True when Connect should select Graph. */
        final boolean restoreGraph;

        /**
         * The constructor stores the open seat.
         * The index, the Aetheris return, and the Graph return are assigned.
         * No tab is selected.
         * No flag on the window is written.
         *
         * @param index The tab index. SSH is 0.
         * @param restoreAetheris True when Connect should select Aetheris.
         * @param restoreGraph True when Connect should select Graph.
         */
        private ProductOpen(int index, boolean restoreAetheris, boolean restoreGraph) {
            this.index = index;
            this.restoreAetheris = restoreAetheris;
            this.restoreGraph = restoreGraph;
        }
    }

    /**
     * The {@code openProductTab} method chooses the tab shown before Connect.
     * The index is SSH.
     * A stored Aetheris word arms the Aetheris return.
     * A stored Graph word arms the Graph return when Enable Graph is on.
     * Enable Graph off leaves a stored Graph word in place and does not arm the return.
     *
     * @param stored The word under {@code ui.product.tab}.
     * @param graphOn True when Enable Graph is on.
     * @return The open seat.
     */
    static ProductOpen openProductTab(String stored, boolean graphOn) {
        boolean aetheris = SshClientProperties.PRODUCT_TAB_AETHERIS.equals(stored);
        boolean graph = SshClientProperties.PRODUCT_TAB_GRAPH.equals(stored) && graphOn;
        return new ProductOpen(0, aetheris, graph);
    }

    /**
     * The {@code connectedProductIndex} method chooses the tab after Connect.
     * An armed Aetheris return selects Aetheris when that tab is enabled.
     * An armed Graph return selects Graph when that tab is enabled.
     * Aetheris wins when both returns are armed.
     * Any other call keeps the current index.
     * The flags are not cleared and no tab is selected.
     *
     * @param current The tab showing now.
     * @param restoreAetheris True when Aetheris is waiting.
     * @param restoreGraph True when Graph is waiting.
     * @param aetherisOn True when the Aetheris tab is enabled.
     * @param graphOn True when the Graph tab is enabled.
     * @return The tab index to show.
     */
    static int connectedProductIndex(
            int current,
            boolean restoreAetheris,
            boolean restoreGraph,
            boolean aetherisOn,
            boolean graphOn) {
        if (restoreAetheris && aetherisOn) {
            return 1;
        }
        if (restoreGraph && graphOn) {
            return 2;
        }
        return current;
    }

    /**
     * The {@code maybeRestoreProductTab} method selects the stored tab after Connect.
     * The current index is read.
     * Aetheris counts as enabled when that tab exists and is enabled.
     * Graph counts as enabled when that tab exists and is enabled.
     * {@link #connectedProductIndex} chooses the next index.
     * A Graph choice returns immediately.
     * That return leaves both restore flags as they are and does not select a tab.
     * The picture post selects Graph.
     * Any other choice clears the Aetheris flag when that return is armed and the Aetheris tab is enabled.
     * The same choice clears the Graph flag when that return is armed and the Graph tab is enabled.
     * A false restore flag leaves the current tab.
     * A disabled tab leaves its flag armed.
     * A next index that is already showing returns without a select.
     * The select does not store the product tab.
     * A select of Aetheris scrolls the notebook to the newest turn.
     * A select of any other index does not scroll the notebook.
     */
    private void maybeRestoreProductTab() {
        int current = productTabs.getSelectedIndex();
        boolean aetherisOn = productTabs.getTabCount() > 1 && productTabs.isEnabledAt(1);
        boolean graphOn = productTabs.getTabCount() > 2 && productTabs.isEnabledAt(2);
        int next = connectedProductIndex(current, restoreAetheris, restoreGraph, aetherisOn, graphOn);
        if (graphSelectWaits(next)) {
            return;
        }
        if (restoreAetheris && aetherisOn) {
            restoreAetheris = false;
        }
        if (restoreGraph && graphOn) {
            restoreGraph = false;
        }
        if (next == current) {
            return;
        }
        suppressProductTabWrite = true;
        productTabs.setSelectedIndex(next);
        suppressProductTabWrite = false;
        if (next == 1) {
            aetherisPanel.landOnNewest();
        }
    }

    /**
     * The {@code installMenu} method builds File, Tools, the token item, and Help.
     * File holds New Term, Close Pane, Import, Settings, and Exit.
     * Tools holds Show Thinking.
     * The token item opens the token window.
     * Help holds Help and About.
     * The menu bar is given to the folding panel.
     * The current font size is applied to that menu.
     */
    private void installMenu() {
        JMenuBar bar = new JMenuBar();
        bar.setBackground(theme.getPanelBackground());
        bar.setForeground(theme.getMenuForeground());
        UIManager.put("Menu.foreground", theme.getMenuForeground());
        UIManager.put("MenuItem.foreground", theme.getMenuForeground());
        JMenu file = new JMenu("File");
        file.setToolTipText("File. New Term, Close Pane, Import, Settings, and Exit.");
        JMenuItem newTerm = new JMenuItem("New Term...");
        newTerm.setToolTipText("Split the focused pane. Horizontal or vertical.");
        /**
         * The listener opens the split dialog.
         */
        newTerm.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                promptAndSplit();
            }
        });
        JMenuItem closePane = new JMenuItem("Close Pane  (Ctrl+Shift+W)");
        closePane.setToolTipText("Close the focused pane. The last pane stays.");
        /**
         * The listener closes the focused pane.
         */
        closePane.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                closeFocusedPane();
            }
        });
        JMenuItem exit = new JMenuItem("Exit");
        exit.setToolTipText("Close Aetheris. A confirm comes first.");
        /**
         * The listener asks to exit.
         */
        exit.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                confirmAndExit();
            }
        });
        JMenuItem importFile = new JMenuItem("Import...");
        importFile.setToolTipText("Read a file into the focused terminal.");
        /**
         * The listener imports a file into the focused pane.
         */
        importFile.addActionListener(new java.awt.event.ActionListener() {
            // @aa-sdd PK-1240 docs/specs/java/org/casserole/app/ui/ssh/ssh.spec.md
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                importIntoSession(requireFocused());
            }
        });
        file.add(newTerm);
        file.add(closePane);
        file.add(importFile);
        file.addSeparator();
        // @aa-sdd PK-1164 docs/specs/java/org/aetheris/swing/swing.spec.md
        JMenuItem settings = new JMenuItem("Settings...");
        settings.setToolTipText("Settings opens the global switches for this window.");
        /**
         * The listener opens settings.
         * A missing notebook does nothing.
         */
        settings.addActionListener(new java.awt.event.ActionListener() {
            // @aa-sdd PK-1164 docs/specs/java/org/aetheris/swing/swing.spec.md
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                if (aetherisPanel != null) {
                    aetherisPanel.openSettings();
                }
            }
        });
        file.add(settings);
        file.add(exit);
        JMenu help = new JMenu("Help");
        help.setToolTipText("Help and About.");
        JMenuItem helpItem = new JMenuItem("Help...");
        helpItem.setToolTipText("Open the help text.");
        /**
         * The listener opens the help text.
         */
        helpItem.addActionListener(new java.awt.event.ActionListener() {
            // @aa-sdd PK-1138 docs/specs/common/formal-plan.spec.md
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                showHelp();
            }
        });
        JMenuItem about = new JMenuItem("About Aetheris...");
        about.setToolTipText("Open About Aetheris.");
        /**
         * The listener opens About.
         */
        about.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                showAbout();
            }
        });
        help.add(helpItem);
        help.add(about);
        JMenu tools = new JMenu(ToolsThinking.MENU);
        tools.setToolTipText("Tools. Show Thinking reveals the plate in front.");
        JMenuItem showThinking = new JMenuItem(ToolsThinking.SHOW);
        showThinking.setToolTipText("Show the thinking pane on the plate in front.");
        /**
         * The listener shows thinking on the plate in front.
         */
        showThinking.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                revealFocusedThinking();
            }
        });
        tools.add(showThinking);
        JMenuItem tokenCalc = new JMenuItem(Vt100TokenWindow.ITEM);
        tokenCalc.setToolTipText("Open the token window for the plate in front.");
        /**
         * The listener opens the token window.
         */
        tokenCalc.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                openTokenCalc();
            }
        });
        // FINESSE:f-150. applyMenuFont owns the live width. A cap stored here clips the title.
        bar.add(file);
        bar.add(tools);
        bar.add(tokenCalc);
        bar.add(help);
        theme.applyPopup(file.getPopupMenu());
        theme.applyPopup(tools.getPopupMenu());
        theme.applyPopup(help.getPopupMenu());
        theme.applyMenuBar(bar);
        foldingPanel.seatMenu(bar);
        foldingPanel.applyMenuFont(connectionPanel.getFontSize());
    }

    /**
     * The {@code openTokenCalc} method opens the token window for the selected tab.
     * A missing notebook returns immediately.
     * The Aetheris tab reveals the notebook token window.
     * The Graph tab reveals the DSL window for the focused login and opens on that login's graph model.
     * While that window is open, each turn paints the ints the model lane published.
     * A held Roux tally reveals the stored character count and block count.
     * Any other SSH pane reveals the session-text length and the non-blank row count.
     * A llama-openapi word opens on the stored pane count.
     * Every other SSH count comes from {@link #sshLiveCount}.
     *
     */
    private void openTokenCalc() {
        int index = productTabs == null ? 0 : productTabs.getSelectedIndex();
        if (aetherisPanel == null) {
            return;
        }
        if (index == 2) {
            final String login = liveUserName(focused);
            aetherisPanel.revealGraphTokenWindow(
                    aetherisPanel.graphEngine(focusedVaultUser()),
                    new AetherisNotebookPanel.TokenPulse() {
                        /**
                         * The {@code read} method returns the DSL pulse for the login captured when this pulse was built.
                         * It calls {@code GraphDesk.dslPulse} with that login.
                         * It does not open the token window.
                         * It does not change the login.
                         *
                         * @return The pulse ints for that login.
                         */
                        @Override
                        public int[] read() {
                            return GraphDesk.dslPulse(login);
                        }
                    });
            return;
        }
        if (ToolsThinking.front(index) == ToolsThinking.Plate.AETHERIS) {
            aetherisPanel.revealTokenWindow();
            return;
        }
        String user = focusedVaultUser();
        String word = Vt100StatusLine.engineWord(sshPaneEngine());
        int used = word.startsWith("llama-openapi") ? focusedLiveCount() : sshLiveCount();
        if (aetherisPanel.rouxSessionHeld(user)) {
            aetherisPanel.revealRouxTokenWindow(
                    used,
                    aetherisPanel.rouxSessionChars(user),
                    aetherisPanel.rouxSessionBlocks(user));
            return;
        }
        String memory = sessionMemoryText();
        aetherisPanel.revealRouxTokenWindow(used, memory.length(), sessionMemoryBlocks(memory));
    }

    /**
     * The {@code revealFocusedThinking} method shows thinking on the selected tab.
     * The Aetheris tab asks the notebook.
     * A missing notebook on that tab returns immediately.
     * The Graph tab asks that user's graph pane.
     * A quiet graph checkbox returns without opening the SSH pane.
     * The SSH tab asks the focused panel.
     * A missing pane or panel returns immediately.
     */
    private void revealFocusedThinking() {
        int index = productTabs == null ? 0 : productTabs.getSelectedIndex();
        if (index == 2) {
            if (aetherisPanel != null) {
                aetherisPanel.revealGraphThinking(sessionVaultUser(focused));
            }
            return;
        }
        if (ToolsThinking.front(index) == ToolsThinking.Plate.AETHERIS) {
            if (aetherisPanel != null) {
                aetherisPanel.revealThinking();
            }
            return;
        }
        if (focused == null || focused.getPanel() == null) {
            return;
        }
        focused.getPanel().revealThinking();
    }

    /**
     * The {@code ABOUT_APP_PX} constant is the About mark edge, in pixels.
     * The value is 64.
     */
    private static final int ABOUT_APP_PX = 64;

    /**
     * The {@code ABOUT_TEXT} constant is the text on the About box.
     */
    private static final String ABOUT_TEXT = "Aetheris Shell\n"
            + "SSH terminal (DarkJediTerm) for the Casserole/Roux host.\n"
            + "Java + Apache MINA SSHD + JediTerm.\n"
            + "\n"
            + "Author: Clay Lambert\n"
            + "Copyright (C) 2026 Clay Lambert <the.sovereign.systems.architect@gmail.com>\n"
            + "Licensed under the MIT License.";

    /**
     * The {@code showAbout} method shows the About dialog.
     * The mark is loaded from {@code /icons/aetheris.jpg} at {@link #ABOUT_APP_PX} pixels.
     * The ground behind the mark is black.
     * Line wrap is off.
     * The column count follows the widest line, measured in widths of the letter m, plus one.
     * The row count is the number of lines.
     * The dialog title is {@code About Aetheris}.
     * The dialog is modal and stays above other windows.
     * The dialog is disposed after it closes.
     */
    private void showAbout() {
        JPanel box = new JPanel(new BorderLayout(0, 12));
        box.setBackground(theme.getPanelBackground());
        JPanel marks = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
        marks.setOpaque(false);
        marks.add(aboutMark("/icons/aetheris.jpg", ABOUT_APP_PX));
        box.add(marks, BorderLayout.NORTH);
        JTextArea area = new JTextArea(ABOUT_TEXT);
        area.setEditable(false);
        // Every About line stays on one row. The width follows the copyright line.
        area.setLineWrap(false);
        area.setWrapStyleWord(false);
        java.awt.FontMetrics aboutMetrics = area.getFontMetrics(area.getFont());
        String[] aboutLines = ABOUT_TEXT.split("\n", -1);
        int aboutRows = aboutLines.length;
        int aboutCols = 1;
        int aboutEm = aboutMetrics.charWidth('m');
        if (aboutEm < 1) {
            aboutEm = 1;
        }
        for (int aboutIndex = 0; aboutIndex < aboutLines.length; aboutIndex++) {
            int wide = aboutMetrics.stringWidth(aboutLines[aboutIndex]);
            int cols = (wide + aboutEm - 1) / aboutEm;
            if (cols + 1 > aboutCols) {
                aboutCols = cols + 1;
            }
        }
        area.setRows(aboutRows);
        area.setColumns(aboutCols);
        area.setBackground(theme.getPanelBackground());
        area.setForeground(theme.getPanelForeground());
        box.add(area, BorderLayout.CENTER);
        JOptionPane pane = new JOptionPane(box, JOptionPane.PLAIN_MESSAGE);
        JDialog dialog = pane.createDialog(this, "About Aetheris");
        dialog.setAlwaysOnTop(true);
        dialog.setModal(true);
        /**
         * The listener brings the About dialog forward when it opens.
         */
        dialog.addWindowListener(new WindowAdapter() {
            // @aa-sdd PK-1138 docs/specs/common/formal-plan.spec.md
            @Override
            public void windowOpened(WindowEvent event) {
                dialog.toFront();
            }
        });
        dialog.setVisible(true);
        dialog.dispose();
    }

    /**
     * The {@code aboutMark} method builds one About image.
     * A missing resource returns an empty label.
     * An icon with a width or height below one returns an empty label.
     * The plate is black and square.
     * The image is drawn with bilinear interpolation.
     * {@link #fillIconGround} turns the light corners black.
     *
     * @param path The resource path.
     * @param edge The square edge, in pixels.
     * @return The label, empty when the file is missing.
     */
    private JLabel aboutMark(String path, int edge) {
        JLabel label = new JLabel();
        URL url = SshClientApp.class.getResource(path);
        if (url == null) {
            return label;
        }
        ImageIcon raw = new ImageIcon(url);
        if (raw.getIconWidth() < 1 || raw.getIconHeight() < 1) {
            return label;
        }
        BufferedImage plate = new BufferedImage(edge, edge, BufferedImage.TYPE_INT_ARGB);
        Graphics2D pen = plate.createGraphics();
        pen.setColor(Color.BLACK);
        pen.fillRect(0, 0, edge, edge);
        pen.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        pen.drawImage(raw.getImage(), 0, 0, edge, edge, null);
        pen.dispose();
        fillIconGround(plate);
        label.setIcon(new ImageIcon(plate));
        return label;
    }

    /**
     * The {@code iconGround} method tests one pixel for the rounded ground.
     * The spread is the highest channel minus the lowest channel.
     * A spread below 28, with a highest channel above 24, returns true.
     *
     * @param rgb The packed pixel.
     * @return True when the pixel is ground.
     */
    private static boolean iconGround(int rgb) {
        int r = (rgb >> 16) & 0xff;
        int g = (rgb >> 8) & 0xff;
        int b = rgb & 0xff;
        int max = Math.max(r, Math.max(g, b));
        int min = Math.min(r, Math.min(g, b));
        return (max - min) < 28 && max > 24;
    }

    /**
     * The {@code fillIconGround} method turns the rounded ground black.
     * A width of zero returns immediately.
     * A height of zero returns immediately.
     * The search starts at the four corners.
     * A pixel that fails {@link #iconGround} stops that branch.
     * A ground pixel becomes opaque black.
     * The search continues to the four neighboring pixels.
     *
     * @param plate The scaled mark.
     */
    private static void fillIconGround(BufferedImage plate) {
        int w = plate.getWidth();
        int h = plate.getHeight();
        if (w == 0 || h == 0) {
            return;
        }
        boolean[] seen = new boolean[w * h];
        int[] stack = new int[w * h];
        int top = 0;
        stack[top] = 0;
        top = top + 1;
        stack[top] = w - 1;
        top = top + 1;
        stack[top] = (h - 1) * w;
        top = top + 1;
        stack[top] = (h - 1) * w + (w - 1);
        top = top + 1;
        while (top > 0) {
            top = top - 1;
            int index = stack[top];
            if (seen[index]) {
                continue;
            }
            seen[index] = true;
            int x = index % w;
            int y = index / w;
            if (!iconGround(plate.getRGB(x, y))) {
                continue;
            }
            plate.setRGB(x, y, 0xff000000);
            if (x > 0) {
                stack[top] = index - 1;
                top = top + 1;
            }
            if (x + 1 < w) {
                stack[top] = index + 1;
                top = top + 1;
            }
            if (y > 0) {
                stack[top] = index - w;
                top = top + 1;
            }
            if (y + 1 < h) {
                stack[top] = index + w;
                top = top + 1;
            }
        }
    }

    /**
     * The {@code showHelp} method shows the client help text.
     * The text area wraps words.
     * The scroll pane prefers 520 by 360.
     * The overlay scroll bars are installed.
     * The dialog title is {@code Help}.
     */
    private void showHelp() {
        String text = "Aetheris Shell\n\n"
                + "Connect: fill host/port/user/password and Connect.\n"
                + "Username combo remembers accounts (if Remember password).\n"
                + "New Term: split the focused pane Horizontal or Vertical.\n"
                + "  Ctrl+Shift+D horizontal   Ctrl+Shift+E vertical   Ctrl+Shift+W close pane\n"
                + "Font size applies to every pane.\n"
                + "Paste: Ctrl+V / Ctrl+Shift+V opens the paste editor. OK inserts the text. Enter in the terminal submits. Load File is the same path.\n"
                + "Import: File menu or the console right-click menu. The file dialog inserts the file at the terminal cursor.\n"
                + "Restart always starts with one pane.\n\n"
                + "On the server: Esc toggles cmd> (medium blue). Type help for commands.\n"
                + "message list is terse; message list verbose is full.\n"
                + "message find by 'text' scans this session (case-insensitive).\n"
                + "One disk-backed login per username; change the combo before Connect on a new pane.";
        JTextArea area = new JTextArea(text);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBackground(theme.getPanelBackground());
        area.setForeground(theme.getPanelForeground());
        JScrollPane scroll = new JScrollPane(area);
        scroll.setPreferredSize(new java.awt.Dimension(520, 360));
        theme.applyScrollPane(scroll);
        JOptionPane.showMessageDialog(this, scroll, "Help", JOptionPane.PLAIN_MESSAGE);
    }

    // @aa-sdd PK-1056 docs/specs/common/formal-plan.spec.md
    // @aa-sdd PK-1022 docs/specs/common/formal-plan.spec.md
    /**
     * The {@code UserFrameListener} receives AMWP frames for one SSH user.
     * Frames are accepted under the stored username.
     * Console thought is offered to the pane that owns the connector.
     */
    // @aa-sdd PK-671 docs/specs/common/formal-plan.spec.md
    private final class UserFrameListener implements AmwpClientListener {
        private final String username;
        private final SshTtyConnector connector;

        /**
         * The constructor stores the username and the connector.
         *
         * @param username The vault name.
         * @param connector The connector that owns the frames.
         */
        private UserFrameListener(String username, SshTtyConnector connector) {
            this.username = username;
            this.connector = connector;
        }

        /**
         * The {@code onAmwpFrame} method accepts one frame.
         * The notebook accepts the frame under the stored username.
         * A frame with no thought text and no end marker returns immediately.
         * Any other frame updates the console thought on the Swing thread.
         *
         * @param frame The AMWP frame.
         */
        @Override
        public void onAmwpFrame(final AmwpFrame frame) {
            boolean openModel = false;
            if (frame != null
                    && frame.getType() == AmwpConstants.TYPE_DATA
                    && frame.getChannel() == AmwpConstants.CHANNEL_A
                    && frame.getPayload() != null) {
                String text = new String(AmwpCodec.stripFragPrefix(frame.getPayload()), StandardCharsets.UTF_8);
                if (text.startsWith("shell_model_result:")) {
                    openModel = takeConsoleOpen(connector);
                }
            }
            aetherisPanel.acceptFrame(username, frame, openModel);
            seatEngineFromFrame(connector, frame);
            final String chunk = aetherisPanel.nilThinkText(frame);
            final boolean end = aetherisPanel.nilThinkEnd(frame);
            if (chunk == null && !end) {
                return;
            }
            /**
             * The runnable offers console thought to the open user.
             * A username that is not open returns immediately.
             * A missing panel returns immediately.
             * The manager binds this pane's strip for the user.
             * The stream writes that strip by reference.
             * Close hides that strip and leaves it in the manager.
             * A model switch that is off drops the chunk.
             * That switch finishes the thought when the frame ends.
             * A switch that is on offers a non-null chunk with the notebook tag.
             * An end marker finishes the thought.
             */
            SwingUtilities.invokeLater(new Runnable() {
                // @aa-sdd PK-1056 docs/specs/common/formal-plan.spec.md
                // @aa-sdd PK-1022 docs/specs/common/formal-plan.spec.md
                @Override
                public void run() {
                    if (!username.equals(aetherisPanel.openUsername())) {
                        return;
                    }
                    SshTerminalPanel panel = panelFor(connector);
                    if (panel == null) {
                        return;
                    }
                    ThinkPaneManager panes = aetherisPanel.thinkPanes();
                    panes.bind(ThinkPaneManager.sshKey(username, panel.surfaceId()), panel.thoughtPane());
                    ThinkStream stream = panes.stream();
                    if (!aetherisPanel.consoleThoughtOpen()) {
                        if (end) {
                            panel.finishConsoleThought(stream);
                        }
                        return;
                    }
                    if (chunk != null) {
                        panel.offerConsoleThought(stream, chunk, aetherisPanel.consoleThoughtTag());
                    }
                    if (end) {
                        panel.finishConsoleThought(stream);
                    }
                }
            });
        }

        /**
         * The {@code seatEngineFromFrame} method stores a shell-model result on the pane that owns the connector.
         * A frame that is not {@code shell_model_result:} returns. The store runs on the Swing thread.
         * The thin strip repaints when that pane is focused. A canvas cell is not this word.
         * The dialog stays as {@code acceptFrame} left it.
         *
         * @param owner The connector that delivered the frame.
         * @param frame The AMWP frame.
         */
        private void seatEngineFromFrame(final SshTtyConnector owner, AmwpFrame frame) {
            if (frame == null || owner == null || frame.getPayload() == null) {
                return;
            }
            if (frame.getType() != AmwpConstants.TYPE_DATA || frame.getChannel() != AmwpConstants.CHANNEL_A) {
                return;
            }
            String text = new String(AmwpCodec.stripFragPrefix(frame.getPayload()), StandardCharsets.UTF_8);
            final String engine = Vt100StatusLine.engineFromShellResult(text);
            if (engine == null) {
                return;
            }
            /**
             * The runnable stores the engine word on the pane and repaints when that pane is focused.
             */
            SwingUtilities.invokeLater(new Runnable() {
                @Override
                public void run() {
                    TerminalSession session = sessionFor(owner);
                    if (session == null) {
                        return;
                    }
                    session.seatEngineLabel(engine);
                    if (session == focused) {
                        paintFrameStatus();
                    }
                }
            });
        }

        /**
         * The {@code onAmwpClosed} method drops this connector.
         * The connector is removed from the aimed set.
         * The notebook is told that the session closed.
         *
         * @param reason The close reason.
         */
        @Override
        public void onAmwpClosed(String reason) {
            aimedSessions.remove(connector);
            aetherisPanel.sessionClosed(username, connector, reason);
        }

        /**
         * The {@code onConsoleModel} method forwards a console model onto the Swing thread.
         *
         * @param model The model name.
         * @param think The thought text.
         */
        @Override
        public void onConsoleModel(final String model, final String think) {
            /**
             * The runnable gives the model and the thought to the notebook.
             */
            SwingUtilities.invokeLater(new Runnable() {
                // @aa-sdd PK-1056 docs/specs/common/formal-plan.spec.md
                @Override
                public void run() {
                    aetherisPanel.onConsoleModel(model, think);
                }
            });
        }
    }

    /**
     * The {@code paintCaption} method sets the native title-bar colors on Windows.
     * A missing operating-system name returns immediately.
     * A name that does not contain {@code windows} returns immediately.
     * A handle of zero returns immediately.
     * {@link #applyCaption} writes the attributes.
     * A failure leaves the window open.
     */
    private void paintCaption() {
        try {
            String os = System.getProperty("os.name");
            if (os == null || os.toLowerCase(Locale.ROOT).indexOf("windows") < 0) {
                return;
            }
            long hwnd = captionHandle();
            if (hwnd == 0L) {
                return;
            }
            applyCaption(hwnd);
        } catch (Throwable ignored) {
        }
    }

    /**
     * The {@code captionHandle} method finds this frame's native window.
     * A null title returns zero.
     * An empty title returns zero.
     * The lookup uses {@code user32} and {@code FindWindowW}.
     * A missing symbol returns zero.
     * The class name is {@code SunAwtFrame}.
     * The class name and the title are UTF-16LE.
     * A null result returns zero.
     *
     * @return The native handle, or zero.
     * @throws Throwable The native lookup failed.
     */
    private long captionHandle() throws Throwable {
        String title = getTitle();
        if (title == null || title.length() == 0) {
            return 0L;
        }
        Linker linker = Linker.nativeLinker();
        try (Arena arena = Arena.ofConfined()) {
            SymbolLookup user = SymbolLookup.libraryLookup("user32", arena);
            MemorySegment symbol = user.find("FindWindowW").orElse(null);
            if (symbol == null) {
                return 0L;
            }
            FunctionDescriptor desc = FunctionDescriptor.of(
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS);
            MethodHandle call = linker.downcallHandle(symbol, desc);
            MemorySegment className = arena.allocateFrom("SunAwtFrame", StandardCharsets.UTF_16LE);
            MemorySegment windowName = arena.allocateFrom(title, StandardCharsets.UTF_16LE);
            MemorySegment found = (MemorySegment) call.invoke(className, windowName);
            if (found == null) {
                return 0L;
            }
            return found.address();
        }
    }

    /**
     * The {@code applyCaption} method writes four window attributes.
     * The library is {@code dwmapi}.
     * The call is {@code DwmSetWindowAttribute}.
     * A missing symbol returns immediately.
     * Attribute 20 is set to 1.
     * Attribute 35 is set to -1.
     * Attribute 34 is set to -1.
     * Attribute 36 is set to -1.
     *
     * @param hwnd The native window.
     * @throws Throwable The native call failed.
     */
    private static void applyCaption(long hwnd) throws Throwable {
        Linker linker = Linker.nativeLinker();
        try (Arena arena = Arena.ofConfined()) {
            SymbolLookup dwm = SymbolLookup.libraryLookup("dwmapi", arena);
            MemorySegment symbol = dwm.find("DwmSetWindowAttribute").orElse(null);
            if (symbol == null) {
                return;
            }
            FunctionDescriptor desc = FunctionDescriptor.of(
                    ValueLayout.JAVA_INT,
                    ValueLayout.ADDRESS,
                    ValueLayout.JAVA_INT,
                    ValueLayout.ADDRESS,
                    ValueLayout.JAVA_INT);
            MethodHandle call = linker.downcallHandle(symbol, desc);
            MemorySegment window = MemorySegment.ofAddress(hwnd);
            captionDword(call, window, 20, 1, arena);
            captionDword(call, window, 35, -1, arena);
            captionDword(call, window, 34, -1, arena);
            captionDword(call, window, 36, -1, arena);
        }
    }

    /**
     * The {@code captionDword} method writes one integer attribute.
     * The value is stored in a four-byte native integer.
     * The call passes that pointer and a size of four.
     *
     * @param call The native method handle.
     * @param window The native window address.
     * @param attribute The attribute number.
     * @param value The integer to write.
     * @param arena The arena that holds the integer.
     * @throws Throwable The native call failed.
     */
    private static void captionDword(
            MethodHandle call, MemorySegment window, int attribute, int value, Arena arena) throws Throwable {
        MemorySegment attr = arena.allocate(ValueLayout.JAVA_INT);
        attr.set(ValueLayout.JAVA_INT, 0, value);
        call.invoke(window, attribute, attr, 4);
    }

    /**
     * The {@code colorRef} method packs a color as {@code 0x00BBGGRR}.
     * Red stays in the low byte.
     * Green is shifted eight bits.
     * Blue is shifted sixteen bits.
     *
     * @param color The color to pack.
     * @return The packed value.
     */
    private static int colorRef(Color color) {
        int red = color.getRed() & 0xff;
        int green = color.getGreen() & 0xff;
        int blue = color.getBlue() & 0xff;
        return red | (green << 8) | (blue << 16);
    }
}
/*****************************************************************************************
 * End of Class: SshClientApp.java 082626
 ****************************************************************************************/
/*****************************************************************************************
 * End of Class: SshClientApp.java 082426
 ****************************************************************************************/
