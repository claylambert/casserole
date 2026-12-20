# Graph

The Graph tab is the picture of a conversation as intents. An intent is a named aim the model read from the turns. A meat word is a concrete word the model attached to an intent. The picture draws the intents, the meat words, and the edges between them.

Every picture in this guide is a screen-shot of the Java desktop. Swing is the Java toolkit that renders the client. The Rust desktop follows the same behavior and look and feel, and Rust matches the Java theme.

## Intent

The canvas holds the turns as cards. The Graph tab holds those same turns as a picture of intents. The picture is how you see the aims the conversation has gathered. A graph that already holds rows takes the newest sealed turn into that picture. An empty graph waits for Load.

## Purpose

You open the Graph tab to read the intents in the conversation. You choose which intents the picture shows. You lay the picture out. You shape a selected intent or a selected meat word. You store a color on an intent. You ask the model to draw the picture again from the conversation. Each new turn keeps that picture current.

## What the tab provides

The tab provides the picture. The tab provides two bars of controls. The tab provides an inspector. The tab provides a closer picture. The bars hold the filter. The bars hold the load. The bars hold the layouts. The bars hold the shaping controls. The inspector lists the intents on the graph. A click in that list centers the intent. A double-click on the picture opens the closer picture. That picture keeps one intent. That picture keeps the meat words of that intent. That picture keeps a door intent. A door intent is an intent the focused intent connects to.

The tab provides a thinking strip for the build that draws the graph. The build is the request that asks the model to draw the picture. The status line shows the link. The status line shows the mood words. The status line shows the facts. The token estimate stays on the bar that paints "est. tokens" and the count.

Enable Graph sits on the connection bar. Turning the switch on opens the Graph tab. Turning the switch off leaves the Graph tab grey. The Graph button is the third tab. SSH is the terminal. Aetheris is the canvas. Graph is this picture.

A divider sits between the picture and the inspector. The width is the space each side keeps. A drag on the divider moves that width. The fold button is the small letter at the left of a bar. The letter opens the bar. The letter closes the bar. The user list sits with the second bar. Choosing a name switches the graph to that connected user.

## Features

The controls below follow the order the Java window uses. The pages under this page hold the section for each control.

The first bar reads WHOLE, REICHENBACH, MODEL, LOAD, STOP, the Fast and Deep word, PALETTE, EVERYTHING, LAYERED, FORCE, and RADIAL. The fold button for the second bar follows those buttons. The second bar reads RESET LAYOUT, the zoom control, a short divider, PIN, SPLIT, MERGE, REJECT, PROMOTE, and DEMOTE. The user list sits at the end of that bar.

### The tab

Enable Graph sits on the connection bar, to the right of Remember password. Turning the switch on opens the Graph tab. Turning the switch off leaves the Graph tab grey. The window stores the switch in the key `ui.graph.enabled`. That key is the stored setting for the switch. If the window last showed the Graph tab, connect returns you to that tab when Enable Graph is on. When Enable Graph is off, the window leaves that remembered tab in place. The Graph button is the third tab. SSH is the terminal. Aetheris is the canvas.

The status line shows the link. The link is the connection state. The status line shows the mood words. A live mood adds the words "mood active". The status line shows the facts. One fact is the vault. The vault is the name of the place this user is connected to. One fact is the mode. The mode is the session mode printed on the line. One fact is the air-gap. The air-gap is the word printed on that line. One fact is the model name. When the Graph tab is the open tab, the status line shows the graph model name in the place that names the model. A blank graph model shows the word pool. Pool is the word the line uses when no graph model is stored. The token estimate stays on the bar that paints "est. tokens" and the count.

The thinking strip is the pane that shows the model building the picture. The build is the request that asks the model to draw the picture. The fold button is the letter at the left of the first bar. An open fold button reads v. A folded fold button reads ^. The window does not remember whether you left the bar open. The second bar starts hidden. A hidden second bar shows v. An open second bar shows ^. The user list shows only while that bar is on screen. Choosing a name switches the graph to that connected user. The palette colors stored for that user return with the name. The width stored for that user returns with the name.

The divider is eleven pixels between the picture and the inspector. The width is the space each side keeps. A drag on the bar moves the width. Each arrow moves the width. The short divider on the second bar separates the layout controls from the buttons that change a selected intent or a selected word.

### The picture

The picture draws intents. The picture draws meat words. The picture draws edges. An intent is a ring. A meat word is a smaller mark. An edge joins an intent to a meat word. An edge can join one intent to another intent. An intent draws larger as more intents are gathered on it. That count is the number of gathered intents. A lone intent is 48 pixels across. The added width is twelve times the whole-number square root of that count. A count below 1 adds no width. A referent is the shared identity of words that name the same thing. A meat word that uses a referent is drawn with the referent mark. A meat word that stands alone is drawn as a small filled mark. On the zoomed-out view of the whole conversation the lone word is drawn as a circle.

A press selects a node. The node is drawn with an electric blue ring. Electric blue is RGB 0, 215, 255. A drag moves that node. A drag that reaches the edge of the view scrolls that edge. Ctrl-drag moves the canvas. The background is the empty part of the picture. The hover text of the empty picture reads "ctrl-drag to move canvas." The picture scrolls on the Apple bar. The Apple bar is the scroll bar. A drag on the moving part of the scroll bar draws the orange frame. The frame is RGB 255, 102, 0.

Zoom sits on the second bar. The label reads Zoom. Minus sits on the left. The percent sits in the middle. Plus sits on the right. Plus steps by 25. Minus steps by 25. The scale stays 25 through 400. A typed percent waits 800 milliseconds. A percent below 25 is kept as 25. A percent above 400 is kept as 400. A fresh picture starts at 100. The percent is not stored.

### The filter

WHOLE shows every intent on the picture. WHOLE shows every intent in the inspector. The tip reads "WHOLE. Show every intent." The click does not send the conversation.

REICHENBACH reads the selected turn. The click fills the allow list. The allow list is the set of intents the sink names for that turn. The sink is the rule that reads the selected turn and names the intents that turn allows. The click does not send the conversation. The tip reads "REICHENBACH. Show the intents the sink allows." The inspector lists the intents that list allows. An intent the sink does not allow stays on the picture. That intent is drawn with an orange hairline. The inspector leaves that intent out of the list.

### Layout

LAYERED places the intents in rows. Each row holds the intent groups. The tip reads "LAYERED. Open the layered reference." FORCE places a neighborhood around one place. The tip reads "FORCE. Open the force reference." RADIAL places rings around the selected intent. The tip reads "RADIAL. Open the radial reference." The layout sets a place for each node. The window stores those places. RESET LAYOUT places the nodes at the stored places again. The tip reads "RESET LAYOUT. Lay the selected layout out again." Zoom stays where you set it.

EVERYTHING opens the clustered wrap when the closer picture is closed. The clustered wrap is the view of the whole conversation. The tip reads "EVERYTHING. Leave the closer picture. Open the clustered wrap." An open closer picture closes first. The places from before the double-click return with that close.

### Shaping

PIN stores the pin on each selected intent. PIN clears that pin when the intent is already pinned. A stored pin fills the center of the ring with a disk of the same color. The tip reads "PIN. Store or clear the pin on each selected intent." The button acts on an intent.

SPLIT splits each selected meat word. The word must use a shared referent. A shared referent is a meat word that more than one surface uses. A surface is a meat word that uses that shared identity. The tip reads "SPLIT. Split each selected meat word." MERGE merges the selected meat words onto one referent. A referent is the shared identity of words that name the same thing. The tip reads "MERGE. Merge the selected meat words."

REJECT stores the reject on each selected intent. REJECT clears that reject when the intent is already rejected. A stored reject paints an orange slash across the ring. A stored reject fades the intent. Clearing a reject that caused the fade restores the intent. The tip reads "REJECT. Store or clear the reject on each selected intent."

PROMOTE promotes each selected meat word into an intent. The tip reads "PROMOTE. Promote each selected meat word." DEMOTE turns each selected intent into a meat word of every intent it joins. The tip reads "DEMOTE. Turn each selected intent into a meat word of every intent it joins."

A right-click on an intent opens a menu. The menu offers Exclude or Include. The menu offers Color. Exclude draws the intent dark gray. Exclude writes the letter E on the cards that intent names. Include releases that gray. Include writes the letter I on the cards the include releases. A command the selection does not allow shows the yellow caution line under the actions. The color of the line is RGB 255, 225, 74. Pin is not possible when the selection is a meat word. Split is not possible when the selection is an intent.

### Color

PALETTE opens a dialog titled Palette. The tip reads "PALETTE. Store a chosen ink." The dialog lists one bar for each color in use. A color in use is a color that at least one intent is using. A color that no intent is using is absent. An edit of a color gives the new color to every node that used the old color. The window stores the color for the connected user.

Color on the right-click menu stores the chosen palette color on the selected intent. A missing palette color shows the line "Color is not possible. Choose a palette color first." A click on a color bar in use selects every intent that uses that color. The picture centers the last of those intents.

### Load

An empty graph waits for Load. LOAD clears this graph. LOAD asks the model to read the conversation and draw the picture again. The thinking strip is the pane for that build. The tip reads "LOAD. Clear this graph and infer the conversation again." STOP stops that load. The tip reads "STOP. Stop this graph load."

The Fast and Deep word starts on Deep. Deep sends the deep preamble. The preamble is the opening text sent with the conversation. The red knob sits on the left. Fast sends the fast preamble. The green knob sits on the right. The tip reads "Fast sends the fast preamble. Deep sends the deep preamble."

MODEL opens Model Config for the build of the picture. Model Config is the dialog that chooses the model. The filter stays as it is. The choice does not add a turn on the canvas. The tip reads "MODEL. Leave the filter as it is."

Clear turns sits on the canvas. The button reads "Clear turns." The press deletes the turns on this canvas. The press leaves one empty turn. The press zeros the graph for that canvas. The status reads "cleared turns on " and the canvas name.

A live mood places its aim on the graph. The aim is an intent. The inspector writes that name in sapphire. Sapphire is RGB 46, 134, 255.

### The inspector

The inspector lists the intents on this graph. The tip reads "Inspector. Read the intents on this graph." The list scrolls on the Apple bar. The Apple bar is the scroll bar. WHOLE lists every intent except a quiet mood. A quiet mood is a mood aim whose mood is not live. REICHENBACH lists the intents the sink allows. A click centers the intent. The selected line is drawn in electric blue. A ctrl-click adds that intent to the selection. The same ctrl-click centers the intent. A live mood aim is drawn in sapphire. The picture still draws a quiet mood. The list leaves that name out.

### The closer picture

A double-click opens the closer picture. The picture keeps that intent. The picture keeps the meat words of that intent. The picture keeps a door intent. A referent mate is another intent that uses a referent. The mate comes in with the surfaces that use the referent. A surface is a meat word that uses that shared identity. A door intent draws alone on a ring around the focused intent. The ring is the opening layout. A drag in this picture stays in this picture.

A later choice of LAYERED lays out this picture only. A later choice of FORCE lays out this picture only. A later choice of RADIAL lays out this picture only. The places of the open layout stay. The zoom stays. EVERYTHING leaves the closer picture. EVERYTHING opens the clustered wrap.

### Turn updates

A sealed turn is a turn the canvas has finished. The turn sends an update. The send returns at once. You do not wait. A graph that already holds rows asks for the newest turn when the build has finished. A build that is still running keeps later turns until that build ends. Those turns are the queue. The inspector foot shows "pending updates: " and the count while turns are waiting. A count of zero hides the row. When Enable Graph is off, the window does not ask. An empty graph still waits for Load.

## Pages

The pages below are the sections of this guide. Each page stays on one part of the Graph tab.

- **[The Graph tab](the-graph-tab/README.md)** describes the controls around the picture. You read about Enable Graph. You read about the return after connect. You read about the status line. You read about the thinking strip. You read about the folds. You read about the user list. You read about the divider.
- **[The picture](the-picture/README.md)** is the drawing of intents, meat words, and edges. You read about the size of an intent. You read about the referent mark. You read about selection. You read about drag. You read about the edge scroll. You read about ctrl-drag. You read about the scroll bar. You read about the orange frame. You read about zoom.
- **[The filter](the-filter/README.md)** is the pair of buttons that choose which intents stay in view. You read about WHOLE. You read about REICHENBACH. An intent the selected turn does not allow stays on the picture. That intent is drawn with an orange hairline.
- **[Layout](layout/README.md)** is the way the picture places each node. You read about LAYERED. You read about FORCE. You read about RADIAL. You read about RESET LAYOUT. You read about EVERYTHING.
- **[Shaping](shaping/README.md)** is the change you make to a selected intent or a selected meat word. You read about PIN. You read about SPLIT. You read about MERGE. You read about REJECT. You read about PROMOTE. You read about DEMOTE. You read about Exclude. You read about Include. You read about the caution line.
- **[Color](color/README.md)** is the palette color stored on an intent. You read about PALETTE. You read about a color edit. You read about Color. You read about the missing-color line. You read about a color in use.
- **[Load](load/README.md)** is the request that asks the model to draw the picture. You read about the empty graph. You read about LOAD. You read about STOP. You read about Deep. You read about Fast. You read about MODEL. You read about Clear turns. You read about the mood aim.
- **[The inspector](the-inspector/README.md)** is the list of intents. You read about the list. You read about the click. You read about the ctrl-click. You read about electric blue. You read about sapphire. You read about the quiet mood.
- **[The closer picture](the-closer-picture/README.md)** is the neighborhood a double-click opens. You read about that intent. You read about its meat words. You read about the referent mate. You read about the door intent. You read about the closer layout. You read about the return to the view of the whole conversation.
- **[Turn updates](turn-updates/README.md)** is the update each sealed turn sends to the model. A sealed turn is a turn the canvas has finished. You read about the update sent at that moment. You read about the queue. You read about the pending line.
