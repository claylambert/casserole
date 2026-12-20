# struct GraphModel

[Rust tree](../../../index.md) · [aetheris-client](../../index.md) · **graph::model**

**Source** `rust/aetheris/aetheris-client/src/graph/model.rs`

```rust
pub struct GraphModel
```

One conversation. A later update does not replace the instance.

## Field Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| String | [`conversation`](#member-conversation) |  |
| Vec<IntentNode> | [`intents`](#member-intents) |  |
| Vec<StoredAct> | [`acts`](#member-acts) |  |
| Vec<String> | [`mood_aims`](#member-mood_aims) |  |
| Vec<String> | [`mood_spent`](#member-mood_spent) |  |
| bool | [`mood_live`](#member-mood_live) |  |
| String | [`mood_line`](#member-mood_line) |  |
| bool | [`mood_turn`](#member-mood_turn) | A quiet Load armed the next live seat. The words wait for that turn. |
| bool | [`mood_new`](#member-mood_new) | The live words are not on the graph yet. The next turn births them. |
| Vec<(String, String)> | [`word_intent`](#member-word_intent) | Word to the intent that holds it. |
| Vec<(String, String)> | [`word_links`](#member-word_links) | Word to each other intent that also holds it. |
| Vec<(String, String, Vec<String>)> | [`referents`](#member-referents) | Referent id, owning intent, surfaces. |
| Vec<(String, String)> | [`word_referent`](#member-word_referent) |  |
| Vec<(String, String, String)> | [`evidence`](#member-evidence) | Intent, card, word. |
| Vec<(String, String)> | [`carries`](#member-carries) | Intent, card. |
| Vec<(String, String, String)> | [`loose_edges`](#member-loose_edges) | Edges whose source is no longer an intent. |
| Vec<(String, NoticeMark)> | [`notices`](#member-notices) | Card id and the mark exclude or include spoke. Load and vacant leave this empty. |
| u64 | [`edited`](#member-edited) | One number for this picture. A mutation takes the next number. A clone keeps the number it copied. |

## Method Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| fn | [`new`](#method-new) |  |
| fn | [`edited`](#method-edited) | The picture generation. The field stamp reads this and does not walk the nodes. |
| fn | [`touch`](#method-touch) |  |
| fn | [`conversation`](#method-conversation) |  |
| fn | [`bind_conversation`](#method-bind_conversation) | The first login names an empty conversation. A named conversation stays. |
| fn | [`intent_ids`](#method-intent_ids) |  |
| fn | [`intent_count`](#method-intent_count) |  |
| fn | [`bare_aim`](#method-bare_aim) | A mood aim that is still a bare intent. |
| fn | [`vacant`](#method-vacant) | LOAD clears the intents. Pins on those intents leave with them. |
| fn | [`set_quiet`](#method-set_quiet) |  |
| fn | [`has_intent`](#method-has_intent) |  |
| fn | [`intent`](#method-intent) |  |
| fn | [`intent_mut`](#method-intent_mut) |  |
| fn | [`add_intent`](#method-add_intent) | Adds an intent. A second call with the same name keeps the first node. |
| fn | [`drop_intent`](#method-drop_intent) | A pinned intent stays. The method returns false and leaves the graph. |
| fn | [`add_edge`](#method-add_edge) |  |
| fn | [`targets`](#method-targets) |  |
| fn | [`add_word`](#method-add_word) |  |
| fn | [`tether`](#method-tether) | The intent that holds this meat word. |
| fn | [`link_word`](#method-link_word) | Both intents keep a line to this word. |
| fn | [`word_edges`](#method-word_edges) |  |
| fn | [`referent`](#method-referent) | One referent. The surfaces become meat on that intent. |
| fn | [`referent_of`](#method-referent_of) |  |
| fn | [`referent_mates`](#method-referent_mates) | Other intents that share a referent of at least two surfaces. |
| fn | [`referent_surface`](#method-referent_surface) | A surface that shares a referent with a word on the focused intent. |
| fn | [`shown`](#method-shown) | The closer picture draws this id. An open picture draws every id. |
| fn | [`door`](#method-door) | An intent joined either way, or named by a meat word of the focus. |
| fn | [`evidence`](#method-evidence) |  |
| fn | [`carry`](#method-carry) |  |
| fn | [`referenced_cards`](#method-referenced_cards) | The canvas cards this intent cites. |
| fn | [`held_edges`](#method-held_edges) | Every stored edge. A loose edge is one whose source is meat. |
| fn | [`evidence_rows`](#method-evidence_rows) |  |
| fn | [`carry_rows`](#method-carry_rows) |  |
| fn | [`referent_rows`](#method-referent_rows) |  |
| fn | [`seat_edge`](#method-seat_edge) | An edge whose source may be meat. Either end may be meat. |
| fn | [`tether_word`](#method-tether_word) |  |
| fn | [`push_link`](#method-push_link) |  |
| fn | [`merge_words`](#method-merge_words) | Two surface words stay one referent on the same intent. |
| fn | [`block`](#method-block) | The sentence that blocks one act. A clear act returns none. |
| fn | [`refused`](#method-refused) |  |
| fn | [`intent_act`](#method-intent_act) |  |
| fn | [`demote_block`](#method-demote_block) |  |
| fn | [`promote_block`](#method-promote_block) |  |
| fn | [`split_block`](#method-split_block) |  |
| fn | [`merge_block`](#method-merge_block) |  |
| fn | [`is_meat`](#method-is_meat) |  |
| fn | [`meat_referent`](#method-meat_referent) |  |
| fn | [`pinned_holder`](#method-pinned_holder) |  |
| fn | [`joined`](#method-joined) | Other intents this intent joins. A relation either way, a shared referent, or a linked meat word. |
| fn | [`linked`](#method-linked) |  |
| fn | [`edge_touches`](#method-edge_touches) |  |
| fn | [`edges_touching`](#method-edges_touching) |  |
| fn | [`scrub_links`](#method-scrub_links) |  |
| fn | [`pull_word`](#method-pull_word) |  |
| fn | [`bind_referent`](#method-bind_referent) |  |
| fn | [`seat_meat`](#method-seat_meat) |  |
| fn | [`split`](#method-split) | A meat word leaves its referent and keeps its own. |
| fn | [`merge`](#method-merge) | The second meat word takes the first word's referent. |
| fn | [`promote`](#method-promote) | One meat word becomes an intent. A pinned holder stays meat. |
| fn | [`demote`](#method-demote) | One joined intent becomes meat on every intent it joins. |
| fn | [`pin`](#method-pin) |  |
| fn | [`reject`](#method-reject) |  |
| fn | [`toggle_flag`](#method-toggle_flag) |  |
| fn | [`pinned`](#method-pinned) |  |
| fn | [`rejected`](#method-rejected) |  |
| fn | [`disabled`](#method-disabled) |  |
| fn | [`set_disabled`](#method-set_disabled) |  |
| fn | [`set_rejected`](#method-set_rejected) |  |
| fn | [`set_pinned`](#method-set_pinned) |  |
| fn | [`excluded`](#method-excluded) |  |
| fn | [`quiet`](#method-quiet) |  |
| fn | [`mark`](#method-mark) | The stored mark. A missing aim is an empty string. A new aim is `stated`. |
| fn | [`set_mark`](#method-set_mark) | Stores `stated` or `inferred`. Any other word leaves the aim as it stands. |
| fn | [`color`](#method-color) |  |
| fn | [`set_color`](#method-set_color) |  |
| fn | [`set_excluded`](#method-set_excluded) | Stores the flag. The stored color stays. |
| fn | [`exclude`](#method-exclude) | Sets the flag and speaks `excluded` for each cited card. |
| fn | [`include`](#method-include) | Clears the flag and speaks `included` for each cited card. |
| fn | [`take_notices`](#method-take_notices) | The speaks waiting for the canvas. The queue is empty after this call. |
| fn | [`speak`](#method-speak) |  |
| fn | [`held_by_another`](#method-held_by_another) |  |
| fn | [`acts`](#method-acts) |  |
| fn | [`update_words`](#method-update_words) | Words split on spaces. Glue leaves. A stored color and a stored pin stay. |
| fn | [`mood_live`](#method-mood_live) |  |
| fn | [`mood_aim`](#method-mood_aim) |  |
| fn | [`mood_spent`](#method-mood_spent) |  |
| fn | [`mood_line`](#method-mood_line) |  |
| fn | [`mood_aims`](#method-mood_aims) |  |
| fn | [`mood_only`](#method-mood_only) | A graph that holds only bare mood seeds. An empty graph is not this case. |
| fn | [`is_node`](#method-is_node) | An intent, or a meat word already tethered. A birth of that name stays meat. |
| fn | [`drop_meat`](#method-drop_meat) | One meat word leaves the aim. The other words stay. |
| fn | [`seat_mood`](#method-seat_mood) | Seats the mood words. A live switch keeps each word as an intent. |
| fn | [`forget_intent`](#method-forget_intent) | Removes one intent, including a pin, and every edge that names it. |
| fn | [`arm_mood_turn`](#method-arm_mood_turn) | A quiet Load arms the next live seat. The words stay off the graph until that turn. |
| fn | [`mood_new`](#method-mood_new) | True when the live mood words are still waiting for the next turn to birth them. |
| fn | [`settle_mood_new`](#method-settle_mood_new) | Clears the new-mood mark once every live aim is an intent. |
| fn | [`ignore_mood`](#method-ignore_mood) | Drops the mood seat. A graph load calls this before the stored rows pour. |

## Field Detail

### conversation

<a id="member-conversation"></a>

```rust
conversation: String
```

### intents

<a id="member-intents"></a>

```rust
intents: Vec<IntentNode>
```

### acts

<a id="member-acts"></a>

```rust
acts: Vec<StoredAct>
```

### mood_aims

<a id="member-mood_aims"></a>

```rust
mood_aims: Vec<String>
```

### mood_spent

<a id="member-mood_spent"></a>

```rust
mood_spent: Vec<String>
```

### mood_live

<a id="member-mood_live"></a>

```rust
mood_live: bool
```

### mood_line

<a id="member-mood_line"></a>

```rust
mood_line: String
```

### mood_turn

<a id="member-mood_turn"></a>

```rust
mood_turn: bool
```

A quiet Load armed the next live seat. The words wait for that turn.

### mood_new

<a id="member-mood_new"></a>

```rust
mood_new: bool
```

The live words are not on the graph yet. The next turn births them.

### word_intent

<a id="member-word_intent"></a>

```rust
word_intent: Vec<(String, String)>
```

Word to the intent that holds it.

### word_links

<a id="member-word_links"></a>

```rust
word_links: Vec<(String, String)>
```

Word to each other intent that also holds it.

### referents

<a id="member-referents"></a>

```rust
referents: Vec<(String, String, Vec<String>)>
```

Referent id, owning intent, surfaces.

### word_referent

<a id="member-word_referent"></a>

```rust
word_referent: Vec<(String, String)>
```

### evidence

<a id="member-evidence"></a>

```rust
evidence: Vec<(String, String, String)>
```

Intent, card, word.

### carries

<a id="member-carries"></a>

```rust
carries: Vec<(String, String)>
```

Intent, card.

### loose_edges

<a id="member-loose_edges"></a>

```rust
loose_edges: Vec<(String, String, String)>
```

Edges whose source is no longer an intent.

### notices

<a id="member-notices"></a>

```rust
notices: Vec<(String, NoticeMark)>
```

Card id and the mark exclude or include spoke. Load and vacant leave this empty.

### edited

<a id="member-edited"></a>

```rust
edited: u64
```

One number for this picture. A mutation takes the next number. A clone keeps the number it copied.

## Method Detail

### new

<a id="method-new"></a>

```rust
pub fn new(conversation: impl Into<String>) -> Self
```

### edited

<a id="method-edited"></a>

```rust
pub fn edited(&self) -> u64
```

The picture generation. The field stamp reads this and does not walk the nodes.

### touch

<a id="method-touch"></a>

```rust
fn touch(&mut self)
```

### conversation

<a id="method-conversation"></a>

```rust
pub fn conversation(&self) -> &str
```

### bind_conversation

<a id="method-bind_conversation"></a>

```rust
pub fn bind_conversation(&mut self, name: &str)
```

The first login names an empty conversation. A named conversation stays.

### intent_ids

<a id="method-intent_ids"></a>

```rust
pub fn intent_ids(&self) -> Vec<String>
```

### intent_count

<a id="method-intent_count"></a>

```rust
pub fn intent_count(&self) -> usize
```

### bare_aim

<a id="method-bare_aim"></a>

```rust
pub fn bare_aim(&self, id: &str) -> bool
```

A mood aim that is still a bare intent.
Meat, an edge, evidence, a carry, or a referent means the ask has already related it.

### vacant

<a id="method-vacant"></a>

```rust
pub fn vacant(&mut self)
```

LOAD clears the intents. Pins on those intents leave with them.
The mood line stays. Its aims return as intents. No onset edge is seated.
A new mood keeps each aim that was still a bare intent. An unborn aim stays off.

### set_quiet

<a id="method-set_quiet"></a>

```rust
pub fn set_quiet(&mut self, name: &str, quiet: bool) -> bool
```

### has_intent

<a id="method-has_intent"></a>

```rust
pub fn has_intent(&self, name: &str) -> bool
```

### intent

<a id="method-intent"></a>

```rust
pub fn intent(&self, name: &str) -> Option<&IntentNode>
```

### intent_mut

<a id="method-intent_mut"></a>

```rust
pub fn intent_mut(&mut self, name: &str) -> Option<&mut IntentNode>
```

### add_intent

<a id="method-add_intent"></a>

```rust
pub fn add_intent(&mut self, name: &str) -> bool
```

Adds an intent. A second call with the same name keeps the first node.

### drop_intent

<a id="method-drop_intent"></a>

```rust
pub fn drop_intent(&mut self, name: &str) -> bool
```

A pinned intent stays. The method returns false and leaves the graph.

### add_edge

<a id="method-add_edge"></a>

```rust
pub fn add_edge(&mut self, from: &str, relation: &str, to: &str) -> bool
```

### targets

<a id="method-targets"></a>

```rust
pub fn targets(&self, from: &str, relation: &str) -> Vec<String>
```

### add_word

<a id="method-add_word"></a>

```rust
pub fn add_word(&mut self, intent: &str, word: &str) -> bool
```

### tether

<a id="method-tether"></a>

```rust
pub fn tether(&self, word: &str) -> Option<&str>
```

The intent that holds this meat word.

### link_word

<a id="method-link_word"></a>

```rust
pub fn link_word(&mut self, word: &str, first: &str, second: &str)
```

Both intents keep a line to this word.

### word_edges

<a id="method-word_edges"></a>

```rust
pub fn word_edges(&self, word: &str) -> Vec<String>
```

### referent

<a id="method-referent"></a>

```rust
pub fn referent(&mut self, referent_id: &str, intent_id: &str, surfaces: &[&str])
```

One referent. The surfaces become meat on that intent.

### referent_of

<a id="method-referent_of"></a>

```rust
pub fn referent_of(&self, word: &str) -> Option<&str>
```

### referent_mates

<a id="method-referent_mates"></a>

```rust
pub fn referent_mates(&self, intent_id: &str) -> Vec<String>
```

Other intents that share a referent of at least two surfaces.

### referent_surface

<a id="method-referent_surface"></a>

```rust
pub fn referent_surface(&self, focus_id: &str, word: &str) -> bool
```

A surface that shares a referent with a word on the focused intent.
A word already on that intent stays with the meat list.

### shown

<a id="method-shown"></a>

```rust
pub fn shown(&self, focus: Option<&str>, id: &str) -> bool
```

The closer picture draws this id. An open picture draws every id.

### door

<a id="method-door"></a>

```rust
fn door(&self, focus: &str, id: &str) -> bool
```

An intent joined either way, or named by a meat word of the focus.

### evidence

<a id="method-evidence"></a>

```rust
pub fn evidence(&mut self, intent_id: &str, card_id: &str, word: &str)
```

### carry

<a id="method-carry"></a>

```rust
pub fn carry(&mut self, intent_id: &str, card_id: &str)
```

### referenced_cards

<a id="method-referenced_cards"></a>

```rust
pub fn referenced_cards(&self, name: &str) -> Vec<String>
```

The canvas cards this intent cites.
A card in the evidence is cited when the row names this intent or one of its meat words.
A card in the carries is cited when the row names this intent.
The same card is returned once. Evidence comes first.
A name that is not an intent returns an empty list.

### held_edges

<a id="method-held_edges"></a>

```rust
pub fn held_edges(&self) -> Vec<(String, String, String)>
```

Every stored edge. A loose edge is one whose source is meat.

### evidence_rows

<a id="method-evidence_rows"></a>

```rust
pub fn evidence_rows(&self) -> Vec<(String, String, String)>
```

### carry_rows

<a id="method-carry_rows"></a>

```rust
pub fn carry_rows(&self) -> Vec<(String, String)>
```

### referent_rows

<a id="method-referent_rows"></a>

```rust
pub fn referent_rows(&self) -> Vec<(String, String, Vec<String>)>
```

### seat_edge

<a id="method-seat_edge"></a>

```rust
pub fn seat_edge(&mut self, from: &str, relation: &str, to: &str)
```

An edge whose source may be meat. Either end may be meat.
Two intents use [`add_edge`](#method-add_edge). A meat end is kept as a loose edge.

### tether_word

<a id="method-tether_word"></a>

```rust
fn tether_word(&mut self, word: &str, intent: &str)
```

### push_link

<a id="method-push_link"></a>

```rust
fn push_link(&mut self, word: &str, end: &str)
```

### merge_words

<a id="method-merge_words"></a>

```rust
pub fn merge_words(&mut self, intent: &str, left: &str, right: &str) -> bool
```

Two surface words stay one referent on the same intent.

### block

<a id="method-block"></a>

```rust
pub fn block(&self, act: &str, name: Option<&str>, other: Option<&str>) -> Option<String>
```

The sentence that blocks one act. A clear act returns none.

### refused

<a id="method-refused"></a>

```rust
fn refused(act: &str, detail: &str) -> String
```

### intent_act

<a id="method-intent_act"></a>

```rust
fn intent_act(&self, id: Option<&str>, act: &str) -> Option<String>
```

### demote_block

<a id="method-demote_block"></a>

```rust
fn demote_block(&self, id: Option<&str>) -> Option<String>
```

### promote_block

<a id="method-promote_block"></a>

```rust
fn promote_block(&self, word: Option<&str>) -> Option<String>
```

### split_block

<a id="method-split_block"></a>

```rust
fn split_block(&self, word: Option<&str>) -> Option<String>
```

### merge_block

<a id="method-merge_block"></a>

```rust
fn merge_block(&self, first: Option<&str>, second: Option<&str>) -> Option<String>
```

### is_meat

<a id="method-is_meat"></a>

```rust
fn is_meat(&self, word: &str) -> bool
```

### meat_referent

<a id="method-meat_referent"></a>

```rust
fn meat_referent(&self, word: &str) -> Option<String>
```

### pinned_holder

<a id="method-pinned_holder"></a>

```rust
fn pinned_holder(&self, word: &str) -> Option<String>
```

### joined

<a id="method-joined"></a>

```rust
fn joined(&self, id: &str) -> Vec<String>
```

Other intents this intent joins. A relation either way, a shared referent, or a linked meat word.

### linked

<a id="method-linked"></a>

```rust
fn linked(&self, id: &str, other: &str) -> bool
```

### edge_touches

<a id="method-edge_touches"></a>

```rust
fn edge_touches(&self, id: &str) -> bool
```

### edges_touching

<a id="method-edges_touching"></a>

```rust
fn edges_touching(&self, id: &str) -> Vec<(String, String, String)>
```

### scrub_links

<a id="method-scrub_links"></a>

```rust
fn scrub_links(&mut self, id: &str)
```

### pull_word

<a id="method-pull_word"></a>

```rust
fn pull_word(&mut self, word: &str)
```

### bind_referent

<a id="method-bind_referent"></a>

```rust
fn bind_referent(&mut self, word: &str, referent_id: &str)
```

### seat_meat

<a id="method-seat_meat"></a>

```rust
fn seat_meat(&mut self, intent_id: &str, word: &str)
```

### split

<a id="method-split"></a>

```rust
pub fn split(&mut self, word: &str) -> bool
```

A meat word leaves its referent and keeps its own.

### merge

<a id="method-merge"></a>

```rust
pub fn merge(&mut self, first: &str, second: &str) -> bool
```

The second meat word takes the first word's referent.

### promote

<a id="method-promote"></a>

```rust
pub fn promote(&mut self, word: &str) -> bool
```

One meat word becomes an intent. A pinned holder stays meat.

### demote

<a id="method-demote"></a>

```rust
pub fn demote(&mut self, id: &str) -> bool
```

One joined intent becomes meat on every intent it joins.

### pin

<a id="method-pin"></a>

```rust
pub fn pin(&mut self, name: &str) -> bool
```

### reject

<a id="method-reject"></a>

```rust
pub fn reject(&mut self, name: &str) -> bool
```

### toggle_flag

<a id="method-toggle_flag"></a>

```rust
fn toggle_flag(&mut self, name: &str, act: &str) -> bool
```

### pinned

<a id="method-pinned"></a>

```rust
pub fn pinned(&self, name: &str) -> bool
```

### rejected

<a id="method-rejected"></a>

```rust
pub fn rejected(&self, name: &str) -> bool
```

### disabled

<a id="method-disabled"></a>

```rust
pub fn disabled(&self, name: &str) -> bool
```

### set_disabled

<a id="method-set_disabled"></a>

```rust
pub fn set_disabled(&mut self, name: &str, on: bool) -> bool
```

### set_rejected

<a id="method-set_rejected"></a>

```rust
pub fn set_rejected(&mut self, name: &str, on: bool) -> bool
```

### set_pinned

<a id="method-set_pinned"></a>

```rust
pub fn set_pinned(&mut self, name: &str, on: bool) -> bool
```

### excluded

<a id="method-excluded"></a>

```rust
pub fn excluded(&self, name: &str) -> bool
```

### quiet

<a id="method-quiet"></a>

```rust
pub fn quiet(&self, name: &str) -> bool
```

### mark

<a id="method-mark"></a>

```rust
pub fn mark(&self, name: &str) -> &str
```

The stored mark. A missing aim is an empty string. A new aim is `stated`.

### set_mark

<a id="method-set_mark"></a>

```rust
pub fn set_mark(&mut self, name: &str, mark: &str)
```

Stores `stated` or `inferred`. Any other word leaves the aim as it stands.

### color

<a id="method-color"></a>

```rust
pub fn color(&self, name: &str) -> Option<&str>
```

### set_color

<a id="method-set_color"></a>

```rust
pub fn set_color(&mut self, name: &str, color: Option<String>) -> bool
```

### set_excluded

<a id="method-set_excluded"></a>

```rust
pub fn set_excluded(&mut self, name: &str, excluded: bool) -> bool
```

Stores the flag. The stored color stays.
Load and vacant use this path. `Self::exclude` and `Self::include` speak.

### exclude

<a id="method-exclude"></a>

```rust
pub fn exclude(&mut self, name: &str)
```

Sets the flag and speaks `excluded` for each cited card.
A card another excluded intent already holds stays off this speak.
A missing intent returns. An intent that already carries the flag returns.

### include

<a id="method-include"></a>

```rust
pub fn include(&mut self, name: &str)
```

Clears the flag and speaks `included` for each cited card.
A card another excluded intent still holds stays off this speak.
A missing intent returns. An intent that is already clear returns.

### take_notices

<a id="method-take_notices"></a>

```rust
pub fn take_notices(&mut self) -> Vec<(String, NoticeMark)>
```

The speaks waiting for the canvas. The queue is empty after this call.

### speak

<a id="method-speak"></a>

```rust
fn speak(&mut self, name: &str, mark: NoticeMark)
```

### held_by_another

<a id="method-held_by_another"></a>

```rust
fn held_by_another(&self, name: &str, card: &str) -> bool
```

### acts

<a id="method-acts"></a>

```rust
pub fn acts(&self) -> &[StoredAct]
```

### update_words

<a id="method-update_words"></a>

```rust
pub fn update_words(&mut self, intent: &str, text: &str)
```

Words split on spaces. Glue leaves. A stored color and a stored pin stay.

### mood_live

<a id="method-mood_live"></a>

```rust
pub fn mood_live(&self) -> bool
```

### mood_aim

<a id="method-mood_aim"></a>

```rust
pub fn mood_aim(&self, name: &str) -> bool
```

### mood_spent

<a id="method-mood_spent"></a>

```rust
pub fn mood_spent(&self, name: &str) -> bool
```

### mood_line

<a id="method-mood_line"></a>

```rust
pub fn mood_line(&self) -> &str
```

### mood_aims

<a id="method-mood_aims"></a>

```rust
pub fn mood_aims(&self) -> &[String]
```

### mood_only

<a id="method-mood_only"></a>

```rust
pub fn mood_only(&self) -> bool
```

A graph that holds only bare mood seeds. An empty graph is not this case.
Meat, an edge, evidence, a carry, or a referent is a walked graph.

### is_node

<a id="method-is_node"></a>

```rust
pub fn is_node(&self, name: &str) -> bool
```

An intent, or a meat word already tethered. A birth of that name stays meat.

### drop_meat

<a id="method-drop_meat"></a>

```rust
pub fn drop_meat(&mut self, intent: &str, word: &str)
```

One meat word leaves the aim. The other words stay.

### seat_mood

<a id="method-seat_mood"></a>

```rust
pub fn seat_mood(&mut self, aims: &[String], on: bool, line: &str)
```

Seats the mood words. A live switch keeps each word as an intent.
A quiet switch disables a mood intent that is already painted.
A mood word that is not painted yet stays excluded.

### forget_intent

<a id="method-forget_intent"></a>

```rust
fn forget_intent(&mut self, name: &str)
```

Removes one intent, including a pin, and every edge that names it.

### arm_mood_turn

<a id="method-arm_mood_turn"></a>

```rust
pub fn arm_mood_turn(&mut self)
```

A quiet Load arms the next live seat. The words stay off the graph until that turn.

### mood_new

<a id="method-mood_new"></a>

```rust
pub fn mood_new(&self) -> bool
```

True when the live mood words are still waiting for the next turn to birth them.

### settle_mood_new

<a id="method-settle_mood_new"></a>

```rust
pub fn settle_mood_new(&mut self)
```

Clears the new-mood mark once every live aim is an intent.
A birth that missed a word leaves the mark for the following turn.

### ignore_mood

<a id="method-ignore_mood"></a>

```rust
pub fn ignore_mood(&mut self)
```

Drops the mood seat. A graph load calls this before the stored rows pour.
The stored rows stay as they were saved. The call does not speak.

---

Copyright 2026 Clay Lambert. MIT License.
Generated by `rust_javadoc_md.py` from the Rust doc comments.
