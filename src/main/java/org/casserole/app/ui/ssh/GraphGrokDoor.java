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

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import org.aetheris.lcarsgraph.GraphDoor;
import org.aetheris.lcarsgraph.GraphDslDriver;
import org.casserole.config.CasseroleProperties;
import org.casserole.llm.GrokCallOptions;
import org.casserole.llm.GrokLlmService;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.yaml.snakeyaml.Yaml;

/**
 * The door sends one intent brief through the Grok chat the shell already uses.
 * The key is not written to a log.
 *
 * @author clayl (2026-11-24)
 */
// @aa-sdd PK-1477 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
public final class GraphGrokDoor implements GraphDoor {

    /** The frontier model Model Config already names. */
    static final String FRONTIER = "grok-4.7";

    private final String model;
    private final GrokLlmService.DeltaSink sink;
    private final Runnable end;
    private final GrokCallOptions seated;
    private DslSession session = new DslSession();
    private boolean fast;
    private String user = "";
    final GrokLlmService.HttpSlot slot = new GrokLlmService.HttpSlot();

    /**
     * The constructor keeps the model id.
     * A Grok engine uses the id after the slash.
     * Any other engine uses {@link #FRONTIER}.
     * The call stays unstreamed.
     *
     * @param engine The engine is the card's execution target. The value may be empty.
     */
    public GraphGrokDoor(String engine) {
        this(engine, null, null);
    }

    /**
     * The constructor keeps the model id and a thought ear.
     * A null ear leaves the call unstreamed.
     * Kind {@code t} is forwarded. Any other kind is dropped.
     * {@code end} runs when the ask returns, including when the call throws.
     *
     * @param engine The engine is the card's execution target. The value may be empty.
     * @param sink The sink hears a reasoning chunk. The value may be null.
     * @param end The end closes the thinking block. The value may be null.
     */
    GraphGrokDoor(String engine, GrokLlmService.DeltaSink sink, Runnable end) {
        this(engine, sink, end, null);
    }

    /**
     * The constructor keeps the model id, a thought ear, and the stored options.
     * A null options value uses {@link #callOptions} for the ear.
     *
     * @param engine The engine is the card's execution target. The value may be empty.
     * @param sink The sink hears a reasoning chunk. The value may be null.
     * @param end The end closes the thinking block. The value may be null.
     * @param seated The options are the stored model options. The value may be null.
     */
    // @aa-sdd L40 aetheris-plan-f-324.001.md FINESSE:f-324
    GraphGrokDoor(String engine, GrokLlmService.DeltaSink sink, Runnable end, GrokCallOptions seated) {
        this.model = modelOf(engine);
        this.sink = sink;
        this.end = end;
        this.seated = seated;
    }

    /**
     * The method keeps the user this door writes on the traffic log.
     * A null name stores empty.
     * Any other name is stored as given.
     * An empty name is written as {@code -} when a later block is logged.
     * The log is not written here.
     * The session stays.
     *
     * @param name The name is the open SSH user. The value may be empty.
     */
    // @aa-sdd L40 aetheris-plan-f-349.001.md FINESSE:f-349
    void seatUser(String name) {
        user = name == null ? "" : name;
    }

    /**
     * The method keeps the session this login already holds.
     * A null session leaves the door's own session.
     * A later update of that login continues the hold. A fresh walk still calls {@link #begin}.
     *
     * @param held The session is that login's DSL window. The value may be null.
     */
    void seatSession(DslSession held) {
        if (held != null) {
            session = held;
        }
    }

    /**
     * The method sends the brief and returns the assistant text.
     * An interrupted thread clears the interrupt status and throws {@link IllegalStateException} with the message stop.
     * A key read from the yaml is set on a new properties object.
     * An empty key leaves those properties null.
     * A null brief is sent as empty.
     * The system message is the preamble for this flag. A later ask sends the brief alone, with the earlier rounds.
     * The heat of the composed text is published.
     * Stored options win. A missing seat uses the ear options.
     * The request is written before the call.
     * A missing result lands an empty message and returns it.
     * A null assistant text is stored as empty.
     * The session keeps the sent text and the assistant text.
     * The heat of the held window is published.
     * A thrown call does not keep the ask.
     * A missing key throws {@link GrokLlmService.KeyMissingException}.
     * A call that was logged writes the assistant text, or the failure text, when the ask returns.
     * {@code end} runs when the ask returns, including when the call throws.
     * The model id stays.
     *
     * @param brief The brief is the intent ask.
     * @return The return value is the assistant text.
     * @throws Exception The exception is a door that does not send.
     */
    // @aa-sdd L40 aetheris-plan-f-350.001.md FINESSE:f-350
    @Override
    public String ask(String brief) throws Exception {
        String message = "";
        Exception failed = null;
        boolean sent = false;
        try {
            if (Thread.interrupted()) {
                throw new IllegalStateException("stop");
            }
            String key = yamlKey();
            CasseroleProperties properties = null;
            if (key.length() > 0) {
                properties = new CasseroleProperties();
                CasseroleProperties.Grok grok = new CasseroleProperties.Grok();
                grok.setApiKey(key);
                properties.setGrok(grok);
            }
            GrokLlmService service = new GrokLlmService(properties);
            String ask = brief == null ? "" : brief;
            String grammar = teaching();
            String text = session.compose(grammar, ask);
            // @aa-sdd L40 aetheris-plan-f-433.001.md FINESSE:f-433
            session.note(text);
            List<Message> messages = seatedMessages(grammar, session.rounds(), ask);
            GrokCallOptions options = seatedOptions();
            // @aa-sdd L40 aetheris-plan-f-349.001.md FINESSE:f-349
            DslTrafficLog.request(user, text);
            sent = true;
            org.springframework.ai.chat.model.ChatResponse response = service.completeFor(
                    model, new Prompt(messages), options, slot, forward());
            if (response == null || response.getResult() == null || response.getResult().getOutput() == null) {
                message = "";
                session.land(text, message);
                // @aa-sdd L40 aetheris-plan-f-433.001.md FINESSE:f-433
                session.note(session.face());
                return "";
            }
            String got = response.getResult().getOutput().getText();
            message = got == null ? "" : got;
            session.land(text, message);
            // @aa-sdd L40 aetheris-plan-f-433.001.md FINESSE:f-433
            session.note(session.face());
            return message;
        } catch (Exception ex) {
            failed = ex;
            throw ex;
        } finally {
            if (sent) {
                DslTrafficLog.response(user, failed == null ? message : failed.toString());
            }
            if (end != null) {
                end.run();
            }
        }
    }

    /**
     * The method cancels the HTTP call this ask is inside.
     * A call that has not published its future returns.
     * The desk does not wait for the cancel.
     */
    // @aa-sdd L40 aetheris-plan-f-335.001.md FINESSE:f-335
    @Override
    public void halt() {
        CompletableFuture<?> future = slot.future;
        if (future != null) {
            future.cancel(true);
        }
    }

    /**
     * The method opens a new DSL session.
     * The next ask sends the preamble.
     */
    // @aa-sdd L40 aetheris-plan-f-350.001.md FINESSE:f-350
    @Override
    public void begin() {
        session.begin();
    }

    /**
     * The method returns the DSL window this door is holding.
     * An ask in flight returns the text that ask sent.
     * A quiet door returns the text the last ask left.
     *
     * @return The return value is that window. It may be empty.
     */
    @Override
    public String context() {
        return session.context();
    }

    /**
     * The method returns the published token count.
     * The caller does not take the session lock.
     *
     * @return The return value is that count.
     */
    // @aa-sdd L40 aetheris-plan-f-433.001.md FINESSE:f-433
    @Override
    public int heat() {
        return session.heat();
    }

    /**
     * The method returns the published character count.
     * The caller does not take the session lock.
     *
     * @return The return value is that count.
     */
    // @aa-sdd L40 aetheris-plan-f-433.001.md FINESSE:f-433
    @Override
    public int heatChars() {
        return session.heatChars();
    }

    /**
     * The method returns the published row count.
     * The caller does not take the session lock.
     *
     * @return The return value is that count.
     */
    // @aa-sdd L40 aetheris-plan-f-433.001.md FINESSE:f-433
    @Override
    public int heatBlocks() {
        return session.heatBlocks();
    }

    /**
     * The method selects the preamble for this walk.
     * A change opens a new session so the other grammar is not appended.
     *
     * @param on The flag is true when the walk sends the fast preamble.
     */
    // @aa-sdd L40 aetheris-plan-f-337.001.md FINESSE:f-337
    // @aa-sdd L40 aetheris-plan-f-351.001.md FINESSE:f-351
    @Override
    public void fast(boolean on) {
        session.useGrammar(on);
        fast = on;
    }

    /**
     * The method returns the preamble this session sends.
     * Fast on returns the fast preamble. Fast off returns the deep preamble.
     *
     * @return The return value is that preamble.
     */
    // @aa-sdd L40 aetheris-plan-f-350.001.md FINESSE:f-350
    // @aa-sdd L40 aetheris-plan-f-351.001.md FINESSE:f-351
    String teaching() {
        return grammarFor(fast);
    }

    /**
     * The method builds the Grok messages for one ask.
     * The system message is the preamble. Earlier rounds follow. The current message is the brief alone.
     *
     * @param grammar The grammar is the preamble.
     * @param rounds The rounds are finished asks and replies.
     * @param ask The ask is this brief.
     * @return The return value is those messages.
     */
    // @aa-sdd L40 aetheris-plan-f-350.001.md FINESSE:f-350
    static List<Message> seatedMessages(String grammar, List<String[]> rounds, String ask) {
        List<Message> messages = new ArrayList<Message>();
        messages.add(new SystemMessage(grammar == null ? "" : grammar));
        if (rounds != null) {
            for (int i = 0; i < rounds.size(); i++) {
                String[] round = rounds.get(i);
                String sent = round == null || round.length == 0 || round[0] == null ? "" : round[0];
                String reply = round == null || round.length < 2 || round[1] == null ? "" : round[1];
                messages.add(new UserMessage(sent));
                messages.add(new AssistantMessage(reply));
            }
        }
        messages.add(new UserMessage(ask == null ? "" : ask));
        return messages;
    }

    /**
     * The method returns the options this door will send.
     * A stored seat wins.
     * A missing seat uses {@link #callOptions} for the ear.
     *
     * @return The return value is the call options.
     */
    GrokCallOptions seatedOptions() {
        if (seated != null) {
            return seated;
        }
        return callOptions(sink != null);
    }

    /**
     * The method builds the call options for an unsaved seat.
     * {@code reasoningEffort} is high.
     * {@code sendReasoningEffort} stays true.
     * {@code maxCompletionTokens} stays {@link GrokCallOptions#FACTORY_MAX_COMPLETION_TOKENS}.
     * A thinking ask sets {@code thinkStream}.
     * A quiet ask leaves the stream off.
     *
     * @param thinking The flag is true when a thought ear is present.
     * @return The return value is those options.
     */
    // @aa-sdd L40 aetheris-plan-f-353.001.md FINESSE:f-353
    static GrokCallOptions callOptions(boolean thinking) { // @aa-sdd PK-1483 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
        GrokCallOptions options = new GrokCallOptions();
        options.reasoningEffort = "high";
        options.sendReasoningEffort = true;
        options.maxCompletionTokens = GrokCallOptions.FACTORY_MAX_COMPLETION_TOKENS;
        options.thinkStream = thinking;
        return options;
    }

    /**
     * The method forwards kind {@code t} when a thought ear is present.
     * A quiet door returns null, so the call stays unstreamed.
     *
     * @return The return value is the forwarding sink, or null.
     */
    private GrokLlmService.DeltaSink forward() {
        if (sink == null) {
            return null;
        }
        return new GrokLlmService.DeltaSink() {
            /**
             * The method forwards one reasoning chunk.
             * Kind {@code t} with text is passed to the ear.
             * A null or empty text returns.
             * Any other kind returns.
             * The session stays.
             *
             * @param kind The kind is the chunk kind.
             * @param text The text is the chunk.
             * @throws Exception The ear throws this exception when the chunk is rejected.
             */
            @Override
            public void delta(char kind, String text) throws Exception {
                if (kind == 't' && text != null && text.length() > 0) {
                    sink.delta(kind, text);
                }
            }
        };
    }

    /**
     * The method returns the grammar for the walk flag.
     * True is the fast preamble. False is the deep preamble.
     *
     * @param fast The flag is true when the walk sends the fast preamble.
     * @return The return value is that preamble.
     */
    // @aa-sdd L40 aetheris-plan-f-351.001.md FINESSE:f-351
    static String grammarFor(boolean fast) {
        return fast ? preamble() : deepPreamble();
    }

    /**
     * The method returns the boot id for the walk flag.
     * True keeps {@code dsl}. False keeps {@code dsl-deep}.
     *
     * @param fast The flag is true when the walk sends the fast preamble.
     * @return The return value is that boot id.
     */
    // @aa-sdd L40 aetheris-plan-f-351.001.md FINESSE:f-351
    static String bootFor(boolean fast) {
        return fast ? DslSession.BOOT : DslSession.BOOT_DEEP;
    }

    /**
     * The method returns the fast session grammar.
     * A fast session sends this text once. Later asks do not repeat it.
     * The invitation shape opens the grammar and closes it. Deep does not send this text.
     * The pool door sends these same words when Fast is on.
     * The configured aim counts replace the two placeholders.
     * A trailing newline on the template is removed by that fill.
     * The door fields stay.
     *
     * @return The return value is the preamble.
     */
    // @aa-sdd L40 aetheris-plan-f-350.001.md FINESSE:f-350
    // @aa-sdd L40 aetheris-plan-f-355.001.md FINESSE:f-355
    // @aa-sdd L40 aetheris-plan-f-440.001.md FINESSE:f-440
    static String preamble() {
        String shape = GraphDslDriver.FAST_SHAPE;
        String text = shape + "\n\n" + """
                You build one graph from one cell at a time. This message is the whole grammar. Later messages are the ask. They name the cell and the graph. They do not repeat this grammar. Do not open a file, a spec, or a source listing.

                Read the window. An aim is a thing that cell is about. Name each aim it carries. Meat is one short word from that cell that belongs to an aim. A relation is how one aim sits with another aim across the window. A meat word on one aim is not that relation. A cell line records that this cell feeds that aim. On opening turn the window may list earlier turns the context still carries, then the sealed turn. The turn line names the sealed turn. Read that reply against those earlier turns. A turn the context left out is absent. You do not decide which turns fit.

                The ask is the stored record. The graph list is the aims already accepted. The second word on a graph line is the mark, stated or inferred. That word is not part of the aim. The quiet list is aims that stay quiet. The constraint list is the user acts you echo. A fact that is not printed in the ask is not available.

                The reply is one block. The first line is intent-pass: 1. The value is the digit 1. No prose before the block. No prose after it. No code fence. No blank line inside it. A blank line ends the block. A key that is not in this message is skipped. One illegal line is dropped. The other lines in the block still land. A later turn may firm a line this turn dropped. Omit a group you are not sure of. A missing meat line is legal. A wrong meat line is dropped.

                Prefer {{aim-words}} words. An aim may expand to {{aim-words-max}} words, at most 64 characters. Two or more words sit in brackets on every line, as [harbor light]. A one-word aim has no brackets. The example aims in this message are kettle and harbor light. An example is not an aim unless the window says that word. These names are never aims: conversation-map, intent-pass, intent-ask, intent-repair. Do not write a color line. Do not write an evidence group, a referent group, a quiet group, or a dropped-word line.

                Write the groups in this order. Omit a group that has no lines. act and shift are always present. A bullet may name its group as its first word.

                A new aim. The window carries a thing the graph list does not name. Write born. Add stated when the cell says the aim in those words. Add inferred when the aim is your reading. An omitted mark is stored as inferred. Write shift: none. Write one cell line. The first word is the turn label copied from the ask. The rest is the aim, the same text as the act line.

                intent-pass: 1
                act:
                - kettle born inferred
                shift: none
                cell:
                - turn-1 kettle
                meat:
                - steam on kettle

                A two-word birth uses the same shape.

                intent-pass: 1
                act:
                - [harbor light] born stated
                shift: none
                cell:
                - turn-1 [harbor light]

                An aim already on the graph, said again with the same reading. Write reinforced. Write no shift line for it. Write one cell line for it. When the block births nothing, drops nothing, and changes nothing, the shift group is the line shift: none.

                An aim already on the graph, whose reading moved. Write revised, then stated or inferred. Write one shift line with that aim and the word changed. Write one cell line.

                An aim already on the graph that this cell lets go. Write retired. Write one shift line with that aim and the word dropped. The aim must be on the graph list. A pinned aim stays. Do not retire it.

                A cell that carries nothing new.

                intent-pass: 1
                act: none
                shift: none

                When that cell is still about an aim the graph already holds, keep those two lines and write one cell line for each such aim.

                Opening fresh births only. Do not write changed. Do not write dropped. Opening turn and opening import may revise and retire. The ask names the opening.

                Meat is optional and short. One line is one word, the word on, and one aim, as steam on kettle. The meat word is a single word from the window. The words and, a, the, and then are not meat. A word shared by two aims is two lines. Both aims must be aims you named in this block or aims on the graph list.

                A relation line names how one aim sits with another. Read that link across the window. The cell does not have to say the relation word. Both aims are aims you named in this block or aims on the graph list. One line names one target. The relations are supports, refines, contains, and pulls against. Pulls against is two words. The first word of the bullet is relation.

                relation:
                - relation kettle supports [harbor light]
                - relation kettle pulls against [harbor light]

                A mention line is written only when the window says it, that, or this for a meat word you wrote in this same block.

                - it sees steam

                Echo every constraint line under constraint-kept. Copy the aim as the ask printed it.

                constraint-kept:
                - pin kettle
                - exclude kettle
                - reject kettle

                A quiet aim stays quiet. Do not birth it again. A retired act quiets the aim. You do not also write a quiet line.

                If a later ask begins with intent-repair: 1, obey the rule line and answer with a full block.
                """ + "\n" + shape;
        return aimProse(text);
    }

    /**
     * The method returns the deep session grammar.
     * A deep session sends this text once. Later asks do not repeat it.
     * The invitation shape opens the grammar and closes it. Fast does not send this text.
     * The pool door sends these same words when Fast is off.
     * The configured aim counts replace the two placeholders.
     * A trailing newline on the template is removed by that fill.
     * The door fields stay.
     *
     * @return The return value is the deep preamble.
     */
    // @aa-sdd L40 aetheris-plan-f-351.001.md FINESSE:f-351
    // @aa-sdd L40 aetheris-plan-f-355.001.md FINESSE:f-355
    // @aa-sdd L40 aetheris-plan-f-439.001.md FINESSE:f-439
    static String deepPreamble() { // @aa-sdd PK-1481 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
        String shape = GraphDslDriver.DEEP_SHAPE;
        String text = shape + "\n\n" + """
                You maintain one graph from one cell at a time. This message is the deep grammar. Later messages are the ask. They name the cell and the graph. They do not repeat this grammar. Do not open a file, a spec, or a source listing.

                Read the window. An aim is a thing that cell is about. Name each aim it carries. A named person in the window is an aim. A named organization in the window is an aim. A one-word name may be meat on the aim that turn is about. A two-word name is an aim. A three-word name is an aim. A name may expand to {{aim-words-max}} words. Birth a person or an organization only when the window prints that name. Mark that birth stated. Meat is one short word from that cell that belongs to an aim. A relation is how one aim sits with another aim across the window. A meat word on one aim is not that relation. A cell line records that this cell feeds that aim. On opening turn the window may list earlier turns the context still carries, then the sealed turn. The turn line names the sealed turn. Read that reply against those earlier turns. A turn the context left out is absent. You do not decide which turns fit.

                The ask is the stored record. The graph list is the aims already accepted. The second word on a graph line is the mark, stated or inferred. That word is not part of the aim. The quiet list is aims that stay quiet. The constraint list is the user acts you echo. A fact that is not printed in the ask is not available.

                When the graph already names the thing, do not birth a second aim for the same reading. Revise the mark, attach meat, or write a relation. A birth is only for a thing the graph list does not name. A person is not the same reading as the theme. An organization is not the same reading as the theme.

                The reply is one block. The first line is intent-pass: 1. The value is the digit 1. No prose before the block. No prose after it. No code fence. No blank line inside it. A blank line ends the block. A key that is not in this message is skipped. One illegal line is dropped. The other lines in the block still land. A later turn may firm a line this turn dropped. Omit a group you are not sure of. A missing meat line is legal. A wrong meat line is dropped.

                Prefer {{aim-words}} words. An aim may expand to {{aim-words-max}} words, at most 64 characters. Two or more words sit in brackets on every line, as [harbor light]. A one-word aim has no brackets. The example aims in this message are kettle and harbor light. An example is not an aim unless the window says that word. These names are never aims: conversation-map, intent-pass, intent-ask, intent-repair. Do not write a color line. Do not write a referent group or a quiet group.

                Write the groups in this order. Omit a group that has no lines. act and shift are always present. A bullet may name its group as its first word.

                A new aim. The window carries a thing the graph list does not name. Write born. Add stated when the cell says the aim in those words. Add inferred when the aim is your reading. An omitted mark is stored as inferred. Write shift: none. Write one cell line. The first word is the turn label copied from the ask. The rest is the aim, the same text as the act line.

                intent-pass: 1
                act:
                - kettle born inferred
                shift: none
                cell:
                - turn-1 kettle
                meat:
                - steam on kettle

                A two-word birth uses the same shape.

                intent-pass: 1
                act:
                - [harbor light] born stated
                shift: none
                cell:
                - turn-1 [harbor light]

                An aim already on the graph, said again with the same reading. Write reinforced. Write no shift line for it. Write one cell line for it. When the block births nothing, drops nothing, and changes nothing, the shift group is the line shift: none.

                An aim already on the graph, whose reading moved. Write revised, then stated or inferred. Write one shift line with that aim and the word changed. Write one cell line.

                An aim already on the graph that this cell lets go. Write retired. Write one shift line with that aim and the word dropped. The aim must be on the graph list. A pinned aim stays. Do not retire it.

                A cell that carries nothing new.

                intent-pass: 1
                act: none
                shift: none

                When that cell is still about an aim the graph already holds, keep those two lines and write one cell line for each such aim.

                Opening fresh births only. Do not write changed. Do not write dropped. Do not write a dropped-word line. A changed line, a dropped line, or a dropped-word line on opening fresh is dropped. The births in that block still land. Opening turn and opening import may revise, retire, and drop a meat word. The ask names the opening.

                Meat is optional and short. One line is one word, the word on, and one aim, as steam on kettle. The meat word is a single word from the window. The words and, a, the, and then are not meat. A word shared by two aims is two lines. Both aims must be aims you named in this block or aims on the graph list.

                A meat word already on an aim, that this cell lets go. Write one shift line. The line is the meat word, then dropped word on, then the aim, as steam dropped word on kettle. The aim is on the graph list. Opening fresh does not write this line.

                A relation line names how one aim sits with another. Read that link across the window. The cell does not have to say the relation word. Both aims are aims you named in this block or aims on the graph list. One line names one target. The relations are supports, refines, contains, pulls against, sits, heads, founded, parent, and partner. Pulls against is two words. Sits, heads, and founded run from a person to an organization. Parent and partner run from a person to a person. The first word of the bullet is relation.

                relation:
                - relation kettle supports [harbor light]
                - relation kettle sits [harbor light]
                - relation kettle pulls against [harbor light]

                A mention line is written only when the window says it, that, or this for a meat word you wrote in this same block.

                - it sees steam

                An evidence line cites a short proof in this cell. The proof is one word, or a bracketed name of at most {{aim-words-max}} words. The line is the aim, the word sees, and that proof, as kettle sees steam. When the ask names the turn, add that turn label, as kettle sees steam turn-1. Evidence does not create an aim. The aim is one you named in this block or one on the graph list. The first word of the bullet is evidence.

                evidence:
                - evidence kettle sees steam
                - evidence kettle sees [bank england] turn-1

                Echo every constraint line under constraint-kept. Copy the aim as the ask printed it.

                constraint-kept:
                - pin kettle
                - exclude kettle
                - reject kettle

                A quiet aim stays quiet. Do not birth it again. A retired act quiets the aim. You do not also write a quiet line.

                If a later ask begins with intent-repair: 1, obey the rule line and answer with a full block.
                """ + "\n" + shape;
        return aimProse(text);
    }

    /**
     * The method fills the configured aim counts.
     * A trailing newline is removed first.
     * The preferred count is {@code casserole.graph.aim-words}.
     * The cap is {@code casserole.graph.aim-words-max}.
     * The cap placeholder is replaced before the preferred placeholder.
     * The door fields stay.
     *
     * @param text The text is the grammar template.
     * @return The return value is the grammar the walk sends.
     */
    // @aa-sdd L40 aetheris-plan-f-446.001.md FINESSE:f-446
    private static String aimProse(String text) {
        if (text.endsWith("\n")) {
            text = text.substring(0, text.length() - 1);
        }
        return text.replace("{{aim-words-max}}", Integer.toString(GraphDslDriver.aimWordsMax()))
                .replace("{{aim-words}}", Integer.toString(GraphDslDriver.aimWords()));
    }

    /**
     * The method teaches the block.
     * A birth is one born line. A cell that adds nothing cites the turn.
     * The fast walk sends {@link #preamble}. The deep walk sends {@link #deepPreamble}. This text stays for the older shape.
     *
     * @return The return value is the system text.
     */
    // @aa-sdd L40 aetheris-plan-f-347.001.md FINESSE:f-347
    static String systemText() {
        return "You assign intent. You read the window lines. You name each aim those lines hold. "
                + "An aim is one, two, or three words. Two or three words sit in brackets. "
                + "The shape name in this message is not an aim. "
                + "Do not emit conversation-map, intent-pass, intent-ask, or intent-repair as an aim. "
                + "A birth is one born line. "
                + "A cell that adds nothing answers with an empty act and an empty shift. "
                + "A cell line is a turn label from the window and one aim. One cell line for each aim this cell carries. "
                + "A birth cites that turn on a cell line. "
                + "Meat is optional and short. "
                + "A relation line is only when this cell names both aims. "
                + "Evidence waits. "
                + "act: none and shift: none are complete groups. "
                + "A pin, an exclude, or a reject is echoed on a constraint-kept line. "
                + "Shape one, a birth. These names are not in the ask:\n"
                + "intent-pass: 1\n"
                + "act:\n"
                + "- [harbor light] born\n"
                + "shift: none\n"
                + "cell:\n"
                + "- turn-1 [harbor light]\n"
                + "Shape two, a cell that adds nothing. These names are not in the ask:\n"
                + "intent-pass: 1\n"
                + "act: none\n"
                + "shift: none\n"
                + "cell:\n"
                + "- turn-1 [harbor light]\n"
                + "Shape three, a stored user act. These names are not in the ask:\n"
                + "intent-pass: 1\n"
                + "act: none\n"
                + "shift: none\n"
                + "constraint-kept:\n"
                + "- pin [harbor light]\n"
                + "cell:\n"
                + "- turn-1 [harbor light]\n"
                + "A repair names a fault. Answer that repair with an intent-pass block.";
    }

    /**
     * The method teaches the light block.
     * A birth is one born line. A cell that adds nothing cites the turn.
     * Meat is optional and short. Evidence waits.
     * The deep teaching stays on {@link #systemText}.
     *
     * @return The return value is the light system text.
     */
    // @aa-sdd L40 aetheris-plan-f-337.001.md FINESSE:f-337
    // @aa-sdd L40 aetheris-plan-f-347.001.md FINESSE:f-347
    static String systemTextLight() {
        return "You assign intent. You read the window lines. You name each aim this cell carries. "
                + "An aim is one, two, or three words. Two or three words sit in brackets. "
                + "The shape name in this message is not an aim. "
                + "Do not emit conversation-map, intent-pass, intent-ask, or intent-repair as an aim. "
                + "A birth is one born line. "
                + "A cell that adds nothing answers with an empty act and an empty shift. "
                + "A cell line is a turn label from the window and one aim. One cell line for each aim this cell carries. "
                + "Meat is optional and short. "
                + "A relation line is only when this cell names both aims. "
                + "Evidence waits. "
                + "act: none and shift: none are complete groups. "
                + "A pin, an exclude, or a reject is echoed on a constraint-kept line. "
                + "Shape:\n"
                + "intent-pass: 1\n"
                + "act:\n"
                + "- kettle born\n"
                + "shift: none\n"
                + "cell:\n"
                + "- turn-1 kettle\n"
                + "A cell that adds nothing:\n"
                + "intent-pass: 1\n"
                + "act: none\n"
                + "shift: none\n"
                + "cell:\n"
                + "- turn-1 kettle\n"
                + "A stored user act:\n"
                + "constraint-kept:\n"
                + "- pin kettle\n"
                + "A repair names a fault. Answer that repair with an intent-pass block.";
    }

    /**
     * The method reads the model id from an engine word.
     * A null word returns {@link #FRONTIER}.
     * The word is trimmed.
     * When a slash has text on both sides and the family is grok, the trimmed id after the slash is returned.
     * The family compare is lowercase.
     * A word that starts with {@code grok-} returns that trimmed word.
     * Any other word returns {@link #FRONTIER}.
     * The engine word stays.
     *
     * @param engine The engine is the card's execution target.
     * @return The return value is the model id.
     */
    static String modelOf(String engine) {
        if (engine == null) {
            return FRONTIER;
        }
        String trimmed = engine.trim();
        int slash = trimmed.indexOf('/');
        if (slash > 0) {
            String family = trimmed.substring(0, slash).toLowerCase(Locale.ROOT);
            String id = trimmed.substring(slash + 1).trim();
            if ("grok".equals(family) && id.length() > 0) {
                return id;
            }
        }
        if (trimmed.toLowerCase(Locale.ROOT).startsWith("grok-")) {
            return trimmed;
        }
        return FRONTIER;
    }

    /**
     * The method reads {@code casserole.grok.api-key}.
     * A missing resource returns an empty string.
     * A root, a casserole value, or a grok value that is not a map returns empty.
     * A key that is not a string returns empty.
     * A string key is trimmed.
     * A runtime failure while reading returns empty.
     * The stream is closed. A close failure is ignored.
     * The value is not written to a log.
     *
     * @return The return value is the key, or an empty string.
     */
    private static String yamlKey() {
        InputStream in = GraphGrokDoor.class.getResourceAsStream("/application.yaml");
        if (in == null) {
            return "";
        }
        try {
            Object loaded = new Yaml().load(in);
            if (!(loaded instanceof Map<?, ?>)) {
                return "";
            }
            Object casserole = ((Map<?, ?>) loaded).get("casserole");
            if (!(casserole instanceof Map<?, ?>)) {
                return "";
            }
            Object grok = ((Map<?, ?>) casserole).get("grok");
            if (!(grok instanceof Map<?, ?>)) {
                return "";
            }
            Object value = ((Map<?, ?>) grok).get("api-key");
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
}
/*****************************************************************************************
 * End of Class: GraphGrokDoor.java 122026
 ****************************************************************************************/
