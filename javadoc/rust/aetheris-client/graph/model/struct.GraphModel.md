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
| Vec<(String, String)> | [`bindings`](#member-bindings) | Lower-case mention to the meat word it names. |
| u64 | [`edited`](#member-edited) | One number for this picture. A mutation takes the next number. A clone keeps the number it copied. |

## Method Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| fn | [`new`](#method-new) | The `new` function builds an empty [`GraphModel`] for one conversation. |
| fn | [`edited`](#method-edited) | The `edited` method returns the picture generation stored on this model. |
| fn | [`touch`](#method-touch) | The `touch` method stores the next picture number on this model. |
| fn | [`conversation`](#method-conversation) | The `conversation` method returns the stored conversation name. |
| fn | [`bind_conversation`](#method-bind_conversation) | The `bind_conversation` method names an empty conversation. |
| fn | [`intent_ids`](#method-intent_ids) | The `intent_ids` method returns the intent names in stored order. |
| fn | [`intent_count`](#method-intent_count) | The `intent_count` method returns how many intents are stored. |
| fn | [`bare_aim`](#method-bare_aim) | The `bare_aim` method reports whether `id` is still a bare intent. |
| fn | [`vacant`](#method-vacant) | The `vacant` method clears the picture and seats the mood aims again. |
| fn | [`set_quiet`](#method-set_quiet) | The `set_quiet` method stores the quiet flag on the intent named `name`. |
| fn | [`has_intent`](#method-has_intent) | The `has_intent` method reports whether an intent is named `name`. |
| fn | [`intent`](#method-intent) | The `intent` method returns the stored intent named `name`. |
| fn | [`intent_mut`](#method-intent_mut) | The `intent_mut` method returns the stored intent named `name` for change. |
| fn | [`add_intent`](#method-add_intent) | The `add_intent` method adds an intent named `name`. |
| fn | [`drop_intent`](#method-drop_intent) | The `drop_intent` method removes the intent named `name` when it is not pinned. |
| fn | [`relate`](#method-relate) | The `relate` method appends edges from `from` to each intent in `targets`. |
| fn | [`add_edge`](#method-add_edge) | The `add_edge` method stores one directed edge from `from` to `to`. |
| fn | [`targets`](#method-targets) | The `targets` method returns the targets of one relation on `from`. |
| fn | [`take_words`](#method-take_words) | The `take_words` method reads `phrase` onto `intent` and keeps the meat already there. |
| fn | [`rewrite_meat`](#method-rewrite_meat) | The `rewrite_meat` method replaces the meat of `intent` with `phrase`. |
| fn | [`meat_words`](#method-meat_words) | The `meat_words` method returns the meat words of `intent` in stored order. |
| fn | [`binding`](#method-binding) | The `binding` method returns the meat word bound to `mention`. |
| fn | [`drop_card_carries`](#method-drop_card_carries) | The `drop_card_carries` method removes carry rows whose card is `card`. |
| fn | [`read_words`](#method-read_words) | The `read_words` method reads `phrase` onto `intent`. |
| fn | [`add_word`](#method-add_word) | The `add_word` method stores `word` as meat on `intent`. |
| fn | [`tether`](#method-tether) | The `tether` method returns the intent that holds `word`. |
| fn | [`link_word`](#method-link_word) | The `link_word` method keeps a line from `word` to `first` and to `second`. |
| fn | [`word_edges`](#method-word_edges) | The `word_edges` method returns the intents linked from `word`. |
| fn | [`referent`](#method-referent) | The `referent` method stores one referent and seats each surface on `intent_id`. |
| fn | [`referent_of`](#method-referent_of) | The `referent_of` method returns the referent id stored for `word`. |
| fn | [`referent_mates`](#method-referent_mates) | The `referent_mates` method returns other intents that share a multi-surface referent with `intent_id`. |
| fn | [`referent_surface`](#method-referent_surface) | The `referent_surface` method reports a surface that shares a referent with meat on `focus_id`. |
| fn | [`shown`](#method-shown) | The `shown` method reports whether the picture draws `id`. |
| fn | [`door`](#method-door) | The `door` method reports whether `id` joins `focus`. |
| fn | [`evidence`](#method-evidence) | The `evidence` method stores one evidence row for `intent_id`, `card_id`, and `word`. |
| fn | [`carry`](#method-carry) | The `carry` method stores one carry row for `intent_id` and `card_id`. |
| fn | [`referenced_cards`](#method-referenced_cards) | The `referenced_cards` method returns the canvas cards `name` cites. |
| fn | [`held_edges`](#method-held_edges) | The `held_edges` method returns every stored edge. |
| fn | [`evidence_rows`](#method-evidence_rows) | The `evidence_rows` method returns a clone of the evidence rows. |
| fn | [`carry_rows`](#method-carry_rows) | The `carry_rows` method returns a clone of the carry rows. |
| fn | [`referent_rows`](#method-referent_rows) | The `referent_rows` method returns a clone of the referent rows. |
| fn | [`seat_edge`](#method-seat_edge) | The `seat_edge` method stores an edge from `from` to `to` that may name meat. |
| fn | [`tether_word`](#method-tether_word) | The `tether_word` method records that `intent` holds `word`. |
| fn | [`push_link`](#method-push_link) | The `push_link` method records a link from `word` to `end`. |
| fn | [`merge_words`](#method-merge_words) | The `merge_words` method gives `right` the referent already stored on `left`. |
| fn | [`block`](#method-block) | The `block` method returns the sentence that blocks one act. |
| fn | [`refused`](#method-refused) | The `refused` function builds the sentence for a blocked act. |
| fn | [`intent_act`](#method-intent_act) | The `intent_act` method returns a block sentence unless `id` is an intent. |
| fn | [`demote_block`](#method-demote_block) | The `demote_block` method returns the sentence that blocks demote of `id`. |
| fn | [`promote_block`](#method-promote_block) | The `promote_block` method returns the sentence that blocks promote of `word`. |
| fn | [`split_block`](#method-split_block) | The `split_block` method returns the sentence that blocks split of `word`. |
| fn | [`merge_block`](#method-merge_block) | The `merge_block` method returns the sentence that blocks merge of `first` and `second`. |
| fn | [`is_meat`](#method-is_meat) | The `is_meat` method reports whether `word` is meat. |
| fn | [`meat_referent`](#method-meat_referent) | The `meat_referent` method returns the referent id stored for `word`. |
| fn | [`pinned_holder`](#method-pinned_holder) | The `pinned_holder` method returns a pinned intent that holds `word`. |
| fn | [`joined`](#method-joined) | The `joined` method returns the other intents that `id` joins. |
| fn | [`linked`](#method-linked) | The `linked` method reports whether meat on `id` links to `other`. |
| fn | [`edge_touches`](#method-edge_touches) | The `edge_touches` method reports whether any stored edge names `id`. |
| fn | [`edges_touching`](#method-edges_touching) | The `edges_touching` method returns every stored edge that names `id`. |
| fn | [`scrub_links`](#method-scrub_links) | The `scrub_links` method drops word links that name `id`, then drops words left with one link. |
| fn | [`pull_word`](#method-pull_word) | The `pull_word` method removes `word` from every intent's meat and from the word maps. |
| fn | [`bind_referent`](#method-bind_referent) | The `bind_referent` method points `word` at `referent_id` and records the surface. |
| fn | [`seat_meat`](#method-seat_meat) | The `seat_meat` method adds `word` as meat on `intent_id` when that word can sit there. |
| fn | [`split`](#method-split) | The `split` method gives `word` its own referent. |
| fn | [`merge`](#method-merge) | The `merge` method gives `second` the referent of `first`. |
| fn | [`promote`](#method-promote) | The `promote` method turns the meat word `word` into an intent. |
| fn | [`demote`](#method-demote) | The `demote` method turns the joined intent `id` into meat on each intent it joins. |
| fn | [`pin`](#method-pin) | The `pin` method toggles the pin on `name`. |
| fn | [`reject`](#method-reject) | The `reject` method toggles the reject flag on `name`. |
| fn | [`toggle_flag`](#method-toggle_flag) | The `toggle_flag` method flips `pin` or `reject` on `name` and records the act. |
| fn | [`pinned`](#method-pinned) | The `pinned` method reports whether the intent named `name` is pinned. |
| fn | [`rejected`](#method-rejected) | The `rejected` method reports whether the intent named `name` is rejected. |
| fn | [`disabled`](#method-disabled) | The `disabled` method reports whether the intent named `name` is disabled. |
| fn | [`set_disabled`](#method-set_disabled) | The `set_disabled` method stores `on` in the disabled flag of `name`. |
| fn | [`set_rejected`](#method-set_rejected) | The `set_rejected` method stores `on` in the rejected flag of `name`. |
| fn | [`set_pinned`](#method-set_pinned) | The `set_pinned` method stores `on` in the pinned flag of `name`. |
| fn | [`excluded`](#method-excluded) | The `excluded` method reports whether the intent named `name` is excluded. |
| fn | [`quiet`](#method-quiet) | The `quiet` method reports whether the intent named `name` is quiet. |
| fn | [`mark`](#method-mark) | The `mark` method returns the stored mark of `name`. |
| fn | [`set_mark`](#method-set_mark) | The `set_mark` method stores `stated` or `inferred` on `name`. |
| fn | [`color`](#method-color) | The `color` method returns the stored color of `name`. |
| fn | [`set_color`](#method-set_color) | The `set_color` method stores `color` on the intent named `name`. |
| fn | [`set_excluded`](#method-set_excluded) | The `set_excluded` method stores `excluded` on `name` and does not speak. |
| fn | [`exclude`](#method-exclude) | The `exclude` method sets the excluded flag on `name` and speaks for the cards it cites. |
| fn | [`include`](#method-include) | The `include` method clears the excluded flag on `name` and speaks for the cards it cited. |
| fn | [`exclude_layer`](#method-exclude_layer) | The `exclude_layer` method excludes the first layer of intents that cite a card `name` cites. |
| fn | [`exclude_for_card`](#method-exclude_for_card) | The `exclude_for_card` method excludes each enabled intent that cites `card`. |
| fn | [`take_notices`](#method-take_notices) | The `take_notices` method returns the speaks waiting for the canvas and clears that queue. |
| fn | [`speak`](#method-speak) | The `speak` method appends a notice for each card `name` cites, except a card another excluded intent holds. |
| fn | [`held_by_another`](#method-held_by_another) | The `held_by_another` method reports whether another excluded intent cites `card`. |
| fn | [`acts`](#method-acts) | The `acts` method returns the stored act rows. |
| fn | [`update_words`](#method-update_words) | The `update_words` method replaces the meat on `intent` with the words in `text`. |
| fn | [`mood_live`](#method-mood_live) | The `mood_live` method reports whether the mood is live. |
| fn | [`mood_aim`](#method-mood_aim) | The `mood_aim` method reports whether `name` is a current mood aim. |
| fn | [`mood_spent`](#method-mood_spent) | The `mood_spent` method reports whether `name` is a spent mood aim. |
| fn | [`mood_line`](#method-mood_line) | The `mood_line` method returns the stored mood line. |
| fn | [`mood_aims`](#method-mood_aims) | The `mood_aims` method returns the current mood aims. |
| fn | [`mood_only`](#method-mood_only) | The `mood_only` method reports a graph that holds only bare mood seeds. |
| fn | [`is_node`](#method-is_node) | The `is_node` method reports whether `name` is an intent or meat already on the graph. |
| fn | [`drop_meat`](#method-drop_meat) | The `drop_meat` method removes one meat word from `intent`. |
| fn | [`seat_mood`](#method-seat_mood) | The `seat_mood` method replaces the mood aims and seats them on the graph. |
| fn | [`forget_intent`](#method-forget_intent) | The `forget_intent` method removes the intent named `name`, including a pin, and the rows that belong to it. |
| fn | [`arm_mood_turn`](#method-arm_mood_turn) | The `arm_mood_turn` method arms the next live mood seat. |
| fn | [`mood_new`](#method-mood_new) | The `mood_new` method reports whether the live mood words are still waiting to be born. |
| fn | [`settle_mood_new`](#method-settle_mood_new) | The `settle_mood_new` method clears the new-mood mark once every live aim is an intent. |
| fn | [`ignore_mood`](#method-ignore_mood) | The `ignore_mood` method drops the mood seat and leaves the stored graph rows. |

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

### bindings

<a id="member-bindings"></a>

```rust
bindings: Vec<(String, String)>
```

Lower-case mention to the meat word it names.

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

The `new` function builds an empty [`GraphModel`](struct.GraphModel.md) for one conversation.
`conversation` is stored with `Into<String>`. The intent, act, mood-aim, mood-spent, word, referent, evidence, carry, loose-edge, and notice lists start empty. `mood_live`, `mood_turn`, and `mood_new` start false. `mood_line` starts empty. `edited` is the number from `next_edit`.
No other model is read. The new model is returned.

### edited

<a id="method-edited"></a>

```rust
pub fn edited(&self) -> u64
```

The `edited` method returns the picture generation stored on this model.
The field stamp reads this and does not walk the nodes. It reads `edited` and returns that `u64`. `self` is not changed.

### touch

<a id="method-touch"></a>

```rust
fn touch(&mut self)
```

The `touch` method stores the next picture number on this model.
It sets `edited` to the value from `next_edit`. Every other field stays.

### conversation

<a id="method-conversation"></a>

```rust
pub fn conversation(&self) -> &str
```

The `conversation` method returns the stored conversation name.
It reads `conversation` and returns that string. `self` is not changed.

### bind_conversation

<a id="method-bind_conversation"></a>

```rust
pub fn bind_conversation(&mut self, name: &str)
```

The `bind_conversation` method names an empty conversation.
The first login names an empty conversation. A named conversation stays.
When `conversation` is empty and `name` is not empty, `conversation` becomes `name`. Any other case leaves `conversation` as it stands. The intents, the mood, the edges, and `edited` stay.

### intent_ids

<a id="method-intent_ids"></a>

```rust
pub fn intent_ids(&self) -> Vec<String>
```

The `intent_ids` method returns the intent names in stored order.
It clones each intent's `name` into a new vector. `self` is not changed. The vector is returned.

### intent_count

<a id="method-intent_count"></a>

```rust
pub fn intent_count(&self) -> usize
```

The `intent_count` method returns how many intents are stored.
It reads the length of `intents`. `self` is not changed. That length is returned.

### bare_aim

<a id="method-bare_aim"></a>

```rust
pub fn bare_aim(&self, id: &str) -> bool
```

The `bare_aim` method reports whether `id` is still a bare intent.
A mood aim that is still a bare intent.
Meat, an edge, evidence, a carry, or a referent means the ask has already related it.
A missing intent returns false. Words, edges, or evidence on that intent return false. A held edge whose source or target is `id` returns false. An evidence row or a carry row whose aim is `id` returns false. A referent row whose owning intent is `id` returns false. Any other stored intent returns true. `self` is not changed.

### vacant

<a id="method-vacant"></a>

```rust
pub fn vacant(&mut self)
```

The `vacant` method clears the picture and seats the mood aims again.
LOAD clears the intents. Pins on those intents leave with them.
The mood line stays. Its aims return as intents. No onset edge is seated.
A new mood keeps each aim that was still a bare intent. An unborn aim stays off.
It advances `edited`. It copies `mood_aims` and reads `mood_live`. When `mood_new` is set, each aim that `bare_aim` accepts is kept aside. It then clears intents, acts, word maps, referents, evidence, carries, and loose edges. Notices, the conversation, the mood line, the mood lists, and the mood flags stay. When `mood_new` is set, it adds each kept aim, excludes that aim when the mood is quiet, and returns. Otherwise it adds every copied aim and excludes each one when the mood is quiet.

### set_quiet

<a id="method-set_quiet"></a>

```rust
pub fn set_quiet(&mut self, name: &str, quiet: bool) -> bool
```

The `set_quiet` method stores the quiet flag on the intent named `name`.
It asks `intent_mut` for `name`, which advances `edited` even when the name is missing. A missing intent returns false and leaves every flag. A stored intent stores the `quiet` argument. Clearing quiet also clears `quiet_by_reject`. Setting quiet leaves `quiet_by_reject` as it stands. The method returns true. The rejected flag and the other intents stay.

### has_intent

<a id="method-has_intent"></a>

```rust
pub fn has_intent(&self, name: &str) -> bool
```

The `has_intent` method reports whether an intent is named `name`.
It returns true when some stored intent has that name. It returns false otherwise. `self` is not changed.

### intent

<a id="method-intent"></a>

```rust
pub fn intent(&self, name: &str) -> Option<&IntentNode>
```

The `intent` method returns the stored intent named `name`.
It returns that node when the name matches. A missing name returns `None`. `self` is not changed.

### intent_mut

<a id="method-intent_mut"></a>

```rust
pub fn intent_mut(&mut self, name: &str) -> Option<&mut IntentNode>
```

The `intent_mut` method returns the stored intent named `name` for change.
It advances `edited` before the lookup, including when `name` is missing. It returns that node when the name matches. A missing name returns `None`. Every field other than `edited` stays until the caller writes the node.

### add_intent

<a id="method-add_intent"></a>

```rust
pub fn add_intent(&mut self, name: &str) -> bool
```

The `add_intent` method adds an intent named `name`.
Adds an intent. A second call with the same name keeps the first node.
An empty `name`, or a name already stored, returns false and leaves the model. Any other name appends an intent whose mark is `stated`, whose flags are clear, whose color is absent, and whose word, edge, and evidence lists are empty. It then advances `edited` and returns true. The older intents stay.

### drop_intent

<a id="method-drop_intent"></a>

```rust
pub fn drop_intent(&mut self, name: &str) -> bool
```

The `drop_intent` method removes the intent named `name` when it is not pinned.
A pinned intent stays. The method returns false and leaves the graph.
A missing name returns false and does not advance `edited`. A pinned intent returns false and does not advance `edited`. Any other name drops that intent, advances `edited`, and returns true. Edges on other intents, word maps, evidence, and carries stay.

### relate

<a id="method-relate"></a>

```rust
pub fn relate(&mut self, relation: &str, from: &str, targets: &[&str])
```

The `relate` method appends edges from `from` to each intent in `targets`.
An empty `relation` returns and leaves the model. A `from` that is not an intent returns and leaves the model.
A target that is not an intent is skipped. A target that is an intent is appended, including when that pair is already stored.
The relation is not checked against [`RELATIONS`](../model.md#constant-relations). A return `pulls against` is appended when the caller names it.
The lookup of the kept targets happens before `intent_mut`. `edited` advances when `from` is an intent.

### add_edge

<a id="method-add_edge"></a>

```rust
pub fn add_edge(&mut self, from: &str, relation: &str, to: &str) -> bool
```

The `add_edge` method stores one directed edge from `from` to `to`.
`relation` must be one of [`RELATIONS`](../model.md#constant-relations), and both `from` and `to` must be intents. Any other call returns false and leaves the model. A `pulls against` edge whose opposite is already stored does not return at that check. The lookup of `from` advances `edited`. The same relation and target already on `from` returns false and adds nothing. Any other pair appends `(relation, to)` on `from` and returns true. No reverse edge is added.

### targets

<a id="method-targets"></a>

```rust
pub fn targets(&self, from: &str, relation: &str) -> Vec<String>
```

The `targets` method returns the targets of one relation on `from`.
It clones each target whose stored relation equals `relation`. A missing `from` returns an empty vector. `self` is not changed.

### take_words

<a id="method-take_words"></a>

```rust
pub fn take_words(&mut self, intent: &str, phrase: &str)
```

The `take_words` method reads `phrase` onto `intent` and keeps the meat already there.
A missing intent returns. A blank phrase adds nothing. Glue is dropped. A mention binds to the previous meat and is not stored.
Any other token is appended once, in its own spelling, and tethered. A word that already has a referent keeps that referent.
A new token stores `name_uuid` of the intent, a newline, and the word on the meat row. The referent map stays.

### rewrite_meat

<a id="method-rewrite_meat"></a>

```rust
pub fn rewrite_meat(&mut self, intent: &str, phrase: &str)
```

The `rewrite_meat` method replaces the meat of `intent` with `phrase`.
A missing intent returns. The meat list is cleared first. A cleared word tethered to this intent loses that tether.
Referents, word links, bindings, edges, evidence, and carries stay through that clear.
A blank phrase leaves the meat empty. Any other phrase is read onto the cleared intent.
A word that already had a meat referent keeps that referent. A new token stores `name_uuid` on the meat row.

### meat_words

<a id="method-meat_words"></a>

```rust
pub fn meat_words(&self, intent: &str) -> Vec<String>
```

The `meat_words` method returns the meat words of `intent` in stored order.
A missing intent returns an empty vector. The intent stays.

### binding

<a id="method-binding"></a>

```rust
pub fn binding(&self, mention: &str) -> Option<&str>
```

The `binding` method returns the meat word bound to `mention`.
The key is the lower-case mention. A mention that was never bound returns `None`. The map stays.

### drop_card_carries

<a id="method-drop_card_carries"></a>

```rust
pub fn drop_card_carries(&mut self, card: &str) -> bool
```

The `drop_card_carries` method removes carry rows whose card is `card`.
A card that is not carried returns false and does not advance `edited`.
A card that is carried is removed, `edited` advances, and the method returns true. Intents stay.

### read_words

<a id="method-read_words"></a>

```rust
fn read_words(&mut self, intent: &str, phrase: &str, replace: bool)
```

The `read_words` method reads `phrase` onto `intent`.
When `replace` is set, the meat list is cleared first and a tether to this intent is dropped for each cleared word.
A blank phrase returns after that clear. The last meat word is the word a mention can bind to.
A mention is `it`, `that`, or `this` in lower case. It binds to that last word when one exists, and it does not become the last word.
Glue is `and`, `a`, `the`, or `then` in lower case, and glue does not become the last word.
Any other token is appended when the list does not already hold that spelling. The token keeps its spelling.
A token that already had a meat referent on this intent keeps it. A new token stores `name_uuid` on the meat row and does not write the referent map.
The token is tethered, including when it was already on the list, and it becomes the last word.

### add_word

<a id="method-add_word"></a>

```rust
pub fn add_word(&mut self, intent: &str, word: &str) -> bool
```

The `add_word` method stores `word` as meat on `intent`.
Glue, or a missing intent, returns false and leaves the model. A word already on that intent is tethered to `intent` and the method returns false. Any other word builds a referent with `name_uuid` from `intent`, a newline, and `word`, appends that meat, tethers the word to `intent`, and returns true. Other meat on the intent stays.

### tether

<a id="method-tether"></a>

```rust
pub fn tether(&self, word: &str) -> Option<&str>
```

The `tether` method returns the intent that holds `word`.
The intent that holds this meat word. It reads `word_intent` and returns that intent. A word with no row returns `None`. `self` is not changed.

### link_word

<a id="method-link_word"></a>

```rust
pub fn link_word(&mut self, word: &str, first: &str, second: &str)
```

The `link_word` method keeps a line from `word` to `first` and to `second`.
Both intents keep a line to this word. It calls `push_link` for `first`, then for `second`. A pair that is already stored is not pushed again. The intent list is not changed.

### word_edges

<a id="method-word_edges"></a>

```rust
pub fn word_edges(&self, word: &str) -> Vec<String>
```

The `word_edges` method returns the intents linked from `word`.
It clones each end in `word_links` whose word equals `word`, in stored order. A word with no links returns an empty vector. `self` is not changed.

### referent

<a id="method-referent"></a>

```rust
pub fn referent(&mut self, referent_id: &str, intent_id: &str, surfaces: &[&str])
```

The `referent` method stores one referent and seats each surface on `intent_id`.
One referent. The surfaces become meat on that intent.
An empty `referent_id`, or a missing intent, returns and leaves the model. Otherwise it advances `edited`. An existing row for `referent_id` takes `intent_id` as its owner. A new row starts with that owner and no surfaces. Each empty entry in `surfaces` is skipped. Each other surface is added to the row when it is not already there, `word_referent` points that surface at `referent_id`, the surface is tethered to `intent_id`, and `add_word` is called. When that intent holds the surface, its meat referent becomes `referent_id`. Other referent rows stay.

### referent_of

<a id="method-referent_of"></a>

```rust
pub fn referent_of(&self, word: &str) -> Option<&str>
```

The `referent_of` method returns the referent id stored for `word`.
It reads `word_referent` and returns that id. A word with no row returns `None`. `self` is not changed.

### referent_mates

<a id="method-referent_mates"></a>

```rust
pub fn referent_mates(&self, intent_id: &str) -> Vec<String>
```

The `referent_mates` method returns other intents that share a multi-surface referent with `intent_id`.
Other intents that share a referent of at least two surfaces.
A missing intent returns an empty vector. Each referent with fewer than two surfaces is skipped. A surface tethered to `intent_id` marks the row as present. Each other tethered surface whose intent exists is kept once. Those other intents are appended when the row is present. `self` is not changed. The vector is returned.

### referent_surface

<a id="method-referent_surface"></a>

```rust
pub fn referent_surface(&self, focus_id: &str, word: &str) -> bool
```

The `referent_surface` method reports a surface that shares a referent with meat on `focus_id`.
A surface that shares a referent with a word on the focused intent.
A word already on that intent stays with the meat list.
A `word` with no referent returns false. A missing referent row returns false. A row with fewer than two surfaces, or a row that does not list `word`, returns false. A word tethered to `focus_id` returns false. Any other row returns true when one of its surfaces is tethered to `focus_id`. `self` is not changed.

### shown

<a id="method-shown"></a>

```rust
pub fn shown(&self, focus: Option<&str>, id: &str) -> bool
```

The `shown` method reports whether the picture draws `id`.
The closer picture draws this id. An open picture draws every id.
A missing `focus` returns true. An `id` equal to `focus` returns true. An intent returns true when `door` joins it to `focus` or `referent_mates` of `focus` names it, and false otherwise. Meat of `focus` whose word is `id` returns true. Any other id returns the result of `referent_surface`. `self` is not changed.

### door

<a id="method-door"></a>

```rust
fn door(&self, focus: &str, id: &str) -> bool
```

The `door` method reports whether `id` joins `focus`.
An intent joined either way, or named by a meat word of the focus.
Each relation in [`RELATIONS`](../model.md#constant-relations) returns true when `focus` targets `id` or `id` targets `focus`. A missing `focus` then returns false. Meat on `focus` returns true when one word link names `id`. Any other pair returns false. `self` is not changed.

### evidence

<a id="method-evidence"></a>

```rust
pub fn evidence(&mut self, intent_id: &str, card_id: &str, word: &str)
```

The `evidence` method stores one evidence row for `intent_id`, `card_id`, and `word`.
A missing intent, an empty `card_id`, or an empty `word` returns and leaves the model. A row that already holds that triple returns and leaves the model. Any other triple is appended. `edited` stays. The older rows stay.

### carry

<a id="method-carry"></a>

```rust
pub fn carry(&mut self, intent_id: &str, card_id: &str)
```

The `carry` method stores one carry row for `intent_id` and `card_id`.
A missing intent, or an empty `card_id`, returns and leaves the model. A row that already holds that pair returns and leaves the model. Any other pair is appended. `edited` stays. The older rows stay.

### referenced_cards

<a id="method-referenced_cards"></a>

```rust
pub fn referenced_cards(&self, name: &str) -> Vec<String>
```

The `referenced_cards` method returns the canvas cards `name` cites.
The canvas cards this intent cites.
A card in the evidence is cited when the row names this intent or one of its meat words.
A card in the carries is cited when the row names this intent.
The same card is returned once. Evidence comes first.
A name that is not an intent returns an empty list.
`self` is not changed.

### held_edges

<a id="method-held_edges"></a>

```rust
pub fn held_edges(&self) -> Vec<(String, String, String)>
```

The `held_edges` method returns every stored edge.
Every stored edge. A loose edge is one whose source is meat.
It clones `loose_edges` first. It then appends each intent edge as the intent name, the relation, and the target. `self` is not changed. That vector is returned.

### evidence_rows

<a id="method-evidence_rows"></a>

```rust
pub fn evidence_rows(&self) -> Vec<(String, String, String)>
```

The `evidence_rows` method returns a clone of the evidence rows.
Each row is the intent, the card, and the word. `self` is not changed. The clone is returned.

### carry_rows

<a id="method-carry_rows"></a>

```rust
pub fn carry_rows(&self) -> Vec<(String, String)>
```

The `carry_rows` method returns a clone of the carry rows.
Each row is the intent and the card. `self` is not changed. The clone is returned.

### referent_rows

<a id="method-referent_rows"></a>

```rust
pub fn referent_rows(&self) -> Vec<(String, String, Vec<String>)>
```

The `referent_rows` method returns a clone of the referent rows.
Each row is the referent id, the owning intent, and the surfaces. `self` is not changed. The clone is returned.

### seat_edge

<a id="method-seat_edge"></a>

```rust
pub fn seat_edge(&mut self, from: &str, relation: &str, to: &str)
```

The `seat_edge` method stores an edge from `from` to `to` that may name meat.
An edge whose source may be meat. Either end may be meat.
Two intents use [`add_edge`](#method-add_edge). A meat end is kept as a loose edge.
An empty `from`, `to`, or `relation` returns and leaves the model. When both ends are intents, it calls `add_edge` and returns. When either end is not a node, it returns and leaves the model. An intent source that already targets `to` with `relation` returns. A loose triple that is already stored returns. Any other triple is appended to `loose_edges` and `edited` advances.

### tether_word

<a id="method-tether_word"></a>

```rust
fn tether_word(&mut self, word: &str, intent: &str)
```

The `tether_word` method records that `intent` holds `word`.
It advances `edited`. An existing `word_intent` row for `word` takes `intent`. A new row is appended otherwise. The other rows stay.

### push_link

<a id="method-push_link"></a>

```rust
fn push_link(&mut self, word: &str, end: &str)
```

The `push_link` method records a link from `word` to `end`.
A pair that is already stored returns and leaves the model. A new pair is appended and `edited` advances. The other links stay.

### merge_words

<a id="method-merge_words"></a>

```rust
pub fn merge_words(&mut self, intent: &str, left: &str, right: &str) -> bool
```

The `merge_words` method gives `right` the referent already stored on `left`.
Two surface words stay one referent on the same intent.
It asks `intent_mut` for `intent`, which advances `edited` even when the name is missing. A missing intent returns false. A missing `left` word returns false. A missing `right` word returns false. Otherwise `right` stores the referent copied from `left`, and the method returns true. The referent rows and `left` stay.

### block

<a id="method-block"></a>

```rust
pub fn block(&self, act: &str, name: Option<&str>, other: Option<&str>) -> Option<String>
```

The `block` method returns the sentence that blocks one act.
The sentence that blocks one act. A clear act returns none.
`demote` uses `demote_block` on `name`. `promote` uses `promote_block` on `name`. `pin`, `reject`, `color`, and `exclude` use `intent_act` on `name`. `split` uses `split_block` on `name`. `merge` uses `merge_block` on `name` and `other`. Any other `act` returns `None`. `self` is not changed.

### refused

<a id="method-refused"></a>

```rust
fn refused(act: &str, detail: &str) -> String
```

The `refused` function builds the sentence for a blocked act.
It returns `act`, the words ` is not possible. `, and `detail`. No model is read.

### intent_act

<a id="method-intent_act"></a>

```rust
fn intent_act(&self, id: Option<&str>, act: &str) -> Option<String>
```

The `intent_act` method returns a block sentence unless `id` is an intent.
A `Some` id that `has_intent` accepts returns `None`. Any other `id` returns the sentence from `refused` for `act` saying that `act` acts on an intent. `self` is not changed.

### demote_block

<a id="method-demote_block"></a>

```rust
fn demote_block(&self, id: Option<&str>) -> Option<String>
```

The `demote_block` method returns the sentence that blocks demote of `id`.
A missing intent returns the sentence that demote acts on an intent. A pinned intent returns the sentence that `id` is pinned. A mood aim returns the sentence that `id` is a mood aim. An intent that joins nothing returns the only-intent sentence when fewer than two intents are stored, and otherwise the sentence that `id` does not join another intent. A joined intent returns `None`. `self` is not changed.

### promote_block

<a id="method-promote_block"></a>

```rust
fn promote_block(&self, word: Option<&str>) -> Option<String>
```

The `promote_block` method returns the sentence that blocks promote of `word`.
A missing `word` is read as empty. Meat whose pinned holder exists returns the sentence that the holder is pinned. Other meat returns `None`. A pinned `word` returns the sentence that it is pinned. An intent returns the sentence that it is already an intent. Any other word returns the sentence that promote acts on a meat word. `self` is not changed.

### split_block

<a id="method-split_block"></a>

```rust
fn split_block(&self, word: Option<&str>) -> Option<String>
```

The `split_block` method returns the sentence that blocks split of `word`.
A missing word, or a word that is not meat, returns the sentence that split acts on a meat word. Meat with no referent returns the sentence that `word` is not a shared referent. Other meat returns `None`. `self` is not changed.

### merge_block

<a id="method-merge_block"></a>

```rust
fn merge_block(&self, first: Option<&str>, second: Option<&str>) -> Option<String>
```

The `merge_block` method returns the sentence that blocks merge of `first` and `second`.
Both values must be meat. That pair returns `None`. Any other pair returns the sentence that merge acts on two meat words. `self` is not changed.

### is_meat

<a id="method-is_meat"></a>

```rust
fn is_meat(&self, word: &str) -> bool
```

The `is_meat` method reports whether `word` is meat.
An empty word returns false. Any other word returns true when `tether` holds it or `word_links` names it. `self` is not changed.

### meat_referent

<a id="method-meat_referent"></a>

```rust
fn meat_referent(&self, word: &str) -> Option<String>
```

The `meat_referent` method returns the referent id stored for `word`.
A non-empty id from `referent_of` is returned. Otherwise the first intent meat whose word is `word` and whose referent is not empty supplies that referent. No such meat returns `None`. `self` is not changed.

### pinned_holder

<a id="method-pinned_holder"></a>

```rust
fn pinned_holder(&self, word: &str) -> Option<String>
```

The `pinned_holder` method returns a pinned intent that holds `word`.
It walks the intent ids. The first pinned intent whose meat includes `word` is returned. Otherwise the first pinned end of `word_edges` for `word` is returned. No such intent returns `None`. `self` is not changed.

### joined

<a id="method-joined"></a>

```rust
fn joined(&self, id: &str) -> Vec<String>
```

The `joined` method returns the other intents that `id` joins.
Other intents this intent joins. A relation either way, a shared referent, or a linked meat word.
A missing intent returns an empty vector. It reads `referent_mates` for `id`. Each other intent is kept when it is a mate, when either intent targets the other on any relation, or when `linked` is true either way. `self` is not changed. The kept names are returned.

### linked

<a id="method-linked"></a>

```rust
fn linked(&self, id: &str, other: &str) -> bool
```

The `linked` method reports whether meat on `id` links to `other`.
A missing `id` returns false. Meat on `id` returns true when one word link names `other`. Any other pair returns false. `self` is not changed.

### edge_touches

<a id="method-edge_touches"></a>

```rust
fn edge_touches(&self, id: &str) -> bool
```

The `edge_touches` method reports whether any stored edge names `id`.
It returns true when `edges_touching` yields a row. An id with no row returns false. `self` is not changed.

### edges_touching

<a id="method-edges_touching"></a>

```rust
fn edges_touching(&self, id: &str) -> Vec<(String, String, String)>
```

The `edges_touching` method returns every stored edge that names `id`.
Intent edges whose source or target is `id` come first. Loose edges whose source or target is `id` follow. `self` is not changed. The rows are returned.

### scrub_links

<a id="method-scrub_links"></a>

```rust
fn scrub_links(&mut self, id: &str)
```

The `scrub_links` method drops word links that name `id`, then drops words left with one link.
It keeps a link only when the word and the end both differ from `id`. Each remaining word with fewer than two links is removed. Words that still have two or more links stay. `edited` and the intent list stay.

### pull_word

<a id="method-pull_word"></a>

```rust
fn pull_word(&mut self, word: &str)
```

The `pull_word` method removes `word` from every intent's meat and from the word maps.
Each intent drops meat whose word is `word`. `word_intent` and `word_links` drop rows for `word`. Referent rows, `word_referent`, and `edited` stay.

### bind_referent

<a id="method-bind_referent"></a>

```rust
fn bind_referent(&mut self, word: &str, referent_id: &str)
```

The `bind_referent` method points `word` at `referent_id` and records the surface.
The owner is the tether of `word`, or empty when there is none. `word_referent` updates that word or appends it. Each intent meat whose word is `word` stores `referent_id`. An existing referent row takes that owner when the owner is not empty, and appends `word` when the surfaces omit it. A new row stores the id, the owner, and `word`. `edited` stays.

### seat_meat

<a id="method-seat_meat"></a>

```rust
fn seat_meat(&mut self, intent_id: &str, word: &str)
```

The `seat_meat` method adds `word` as meat on `intent_id` when that word can sit there.
A missing intent, an empty `word`, a `word` equal to `intent_id`, or a `word` that is itself an intent returns and leaves the model. Any other word is passed to `add_word`. The result of `add_word` is ignored.

### split

<a id="method-split"></a>

```rust
pub fn split(&mut self, word: &str) -> bool
```

The `split` method gives `word` its own referent.
A meat word leaves its referent and keeps its own.
A block from `block` for `split` returns false and leaves the model. The new id is `word`, a hyphen, and `referent`. When the old referent differs from that id, `word` is removed from the old row and an emptied row is dropped. `bind_referent` then stores the new id. The method returns true. Other surfaces on the old referent stay.

### merge

<a id="method-merge"></a>

```rust
pub fn merge(&mut self, first: &str, second: &str) -> bool
```

The `merge` method gives `second` the referent of `first`.
The second meat word takes the first word's referent.
A block from `block` for `merge` returns false and leaves the model. The intent is the tether of `first`, or empty. The referent is the meat referent of `first`, or `first`, a hyphen, and `referent`. `bind_referent` stores that id on `first`. When `second` has a different referent, `second` is removed from that row and an emptied row is dropped. `bind_referent` stores the same id on `second`. The row then takes the tether of `first` when that tether is not empty. The method returns true.

### promote

<a id="method-promote"></a>

```rust
pub fn promote(&mut self, word: &str) -> bool
```

The `promote` method turns the meat word `word` into an intent.
One meat word becomes an intent. A pinned holder stays meat.
A block from `block` for `promote` returns false and leaves the model. The tether is kept when it differs from `word`. Each linked intent that differs from `word` and is not already kept is kept. A missing intent named `word` is added. `pull_word` then removes `word` from the meat lists. When an edge already names `word`, the method returns true and adds no `contains` edge. Otherwise each kept home that is still an intent gains a `contains` edge to `word`, and the method returns true.

### demote

<a id="method-demote"></a>

```rust
pub fn demote(&mut self, id: &str) -> bool
```

The `demote` method turns the joined intent `id` into meat on each intent it joins.
One joined intent becomes meat on every intent it joins.
A block from `block` for `demote` returns false and leaves the model. It reads the joined intents, the meat words on `id`, and the edges that name `id`. `drop_intent` then removes `id`. A false result from `drop_intent` returns false. `word_intent` drops rows whose word or owner is `id`. `scrub_links` runs for `id`. Each joined intent receives `id` and each carried word through `seat_meat`. Each kept edge whose source is `id`, or whose source is not an intent, is passed to `seat_edge`. Edges from a remaining intent toward `id` stay on that intent. The method returns true.

### pin

<a id="method-pin"></a>

```rust
pub fn pin(&mut self, name: &str) -> bool
```

The `pin` method toggles the pin on `name`.
It calls `toggle_flag` with `name` and `pin` and returns that result. It does not write any other field itself.

### reject

<a id="method-reject"></a>

```rust
pub fn reject(&mut self, name: &str) -> bool
```

The `reject` method toggles the reject flag on `name`.
It calls `toggle_flag` with `name` and `reject` and returns that result. It does not write any other field itself.

### toggle_flag

<a id="method-toggle_flag"></a>

```rust
fn toggle_flag(&mut self, name: &str, act: &str) -> bool
```

The `toggle_flag` method flips `pin` or `reject` on `name` and records the act.
It asks `intent_mut` for `name`, which advances `edited` even when the name is missing. A missing intent returns false. `pin` flips `pinned` and keeps the new value. `reject` flips `rejected`. When reject turns on, `quiet_by_reject` records whether the intent was loud, and `quiet` is set. When reject turns off and `quiet_by_reject` is set, `quiet` and `quiet_by_reject` both clear. When reject turns off and `quiet_by_reject` is clear, `quiet` stays. Any other `act` returns false and leaves the flags. A flag that ends set appends a stored act whose word and other text are empty. A flag that ends clear drops stored acts with that `act` and `name`. The method returns true.

### pinned

<a id="method-pinned"></a>

```rust
pub fn pinned(&self, name: &str) -> bool
```

The `pinned` method reports whether the intent named `name` is pinned.
A missing intent returns false. A stored intent returns its `pinned` flag. `self` is not changed.

### rejected

<a id="method-rejected"></a>

```rust
pub fn rejected(&self, name: &str) -> bool
```

The `rejected` method reports whether the intent named `name` is rejected.
A missing intent returns false. A stored intent returns its `rejected` flag. `self` is not changed.

### disabled

<a id="method-disabled"></a>

```rust
pub fn disabled(&self, name: &str) -> bool
```

The `disabled` method reports whether the intent named `name` is disabled.
A missing intent returns false. A stored intent returns its `disabled` flag. `self` is not changed.

### set_disabled

<a id="method-set_disabled"></a>

```rust
pub fn set_disabled(&mut self, name: &str, on: bool) -> bool
```

The `set_disabled` method stores `on` in the disabled flag of `name`.
It asks `intent_mut` for `name`, which advances `edited` even when the name is missing. A missing intent returns false and leaves the flags. A stored intent sets `disabled` to `on` and returns true. The other flags stay. No act row is written.

### set_rejected

<a id="method-set_rejected"></a>

```rust
pub fn set_rejected(&mut self, name: &str, on: bool) -> bool
```

The `set_rejected` method stores `on` in the rejected flag of `name`.
It asks `intent_mut` for `name`, which advances `edited` even when the name is missing. A missing intent returns false and leaves the flags. A stored intent sets `rejected` to `on`. When `on` is set and the intent is already quiet, `quiet_by_reject` is set. When `on` is set and the intent is not quiet, `quiet_by_reject` stays. Clearing reject does not change `quiet` or `quiet_by_reject`. The method does not force quiet on. It returns true. No act row is written.

### set_pinned

<a id="method-set_pinned"></a>

```rust
pub fn set_pinned(&mut self, name: &str, on: bool) -> bool
```

The `set_pinned` method stores `on` in the pinned flag of `name`.
It asks `intent_mut` for `name`, which advances `edited` even when the name is missing. A missing intent returns false and leaves the flags. A stored intent sets `pinned` to `on` and returns true. The other flags stay. No act row is written.

### excluded

<a id="method-excluded"></a>

```rust
pub fn excluded(&self, name: &str) -> bool
```

The `excluded` method reports whether the intent named `name` is excluded.
A missing intent returns false. A stored intent returns its `excluded` flag. `self` is not changed.

### quiet

<a id="method-quiet"></a>

```rust
pub fn quiet(&self, name: &str) -> bool
```

The `quiet` method reports whether the intent named `name` is quiet.
A missing intent returns false. A stored intent returns its `quiet` flag. `self` is not changed.

### mark

<a id="method-mark"></a>

```rust
pub fn mark(&self, name: &str) -> &str
```

The `mark` method returns the stored mark of `name`.
The stored mark. A missing aim is an empty string. A new aim is `stated`.
It reads the `mark` field. A missing intent returns `""`. `self` is not changed.

### set_mark

<a id="method-set_mark"></a>

```rust
pub fn set_mark(&mut self, name: &str, mark: &str)
```

The `set_mark` method stores `stated` or `inferred` on `name`.
Stores `stated` or `inferred`. Any other word leaves the aim as it stands.
A `mark` other than those two words returns and does not advance `edited`. It then asks `intent_mut` for `name`, which advances `edited` even when the name is missing. A stored intent replaces its mark. A missing intent leaves the intents as they stand.

### color

<a id="method-color"></a>

```rust
pub fn color(&self, name: &str) -> Option<&str>
```

The `color` method returns the stored color of `name`.
A missing intent, or an intent with no color, returns `None`. A stored color returns that text. `self` is not changed.

### set_color

<a id="method-set_color"></a>

```rust
pub fn set_color(&mut self, name: &str, color: Option<String>) -> bool
```

The `set_color` method stores `color` on the intent named `name`.
It asks `intent_mut` for `name`, which advances `edited` even when the name is missing. A missing intent returns false and leaves the colors. A stored intent replaces `color`, including with `None`, and returns true. The other flags stay.

### set_excluded

<a id="method-set_excluded"></a>

```rust
pub fn set_excluded(&mut self, name: &str, excluded: bool) -> bool
```

The `set_excluded` method stores `excluded` on `name` and does not speak.
Stores the flag. The stored color stays.
Load and vacant use this path. `Self::exclude` and `Self::include` speak.
It asks `intent_mut` for `name`, which advances `edited` even when the name is missing. A missing intent returns false. The same flag already stored returns false. A different flag is stored and the method returns true. Notices stay.

### exclude

<a id="method-exclude"></a>

```rust
pub fn exclude(&mut self, name: &str)
```

The `exclude` method sets the excluded flag on `name` and speaks for the cards it cites.
Sets the flag and speaks `excluded` for each cited card.
A card another excluded intent already holds stays off this speak.
A missing intent returns. An intent that already carries the flag returns.
A missing intent, or an intent that is already excluded, returns and leaves the model. Otherwise `intent_mut` sets the flag and `speak` is called with [`NoticeMark::Excluded`](../notice/enum.NoticeMark.md#member-excluded).

### include

<a id="method-include"></a>

```rust
pub fn include(&mut self, name: &str)
```

The `include` method clears the excluded flag on `name` and speaks for the cards it cited.
Clears the flag and speaks `included` for each cited card.
A card another excluded intent still holds stays off this speak.
A missing intent returns. An intent that is already clear returns.
A missing intent, or an intent that is not excluded, returns and leaves the model. Otherwise `intent_mut` clears the flag and `speak` is called with [`NoticeMark::Included`](../notice/enum.NoticeMark.md#member-included).

### exclude_layer

<a id="method-exclude_layer"></a>

```rust
pub fn exclude_layer(&mut self, name: &str)
```

The `exclude_layer` method excludes the first layer of intents that cite a card `name` cites.
A missing intent returns. An intent that is not excluded returns.
Each other intent that cites one of those cards is marked excluded. A disabled intent stays. An intent that is already excluded stays.
The call does not speak. The other cards those intents cite stay. An intent that cites only a further card stays.

### exclude_for_card

<a id="method-exclude_for_card"></a>

```rust
pub fn exclude_for_card(&mut self, card: &str) -> bool
```

The `exclude_for_card` method excludes each enabled intent that cites `card`.
An empty card returns false. A disabled intent stays. An intent that is already excluded stays.
The call does not speak. An intent that does not cite the card stays.
It returns true when one intent was marked excluded.

### take_notices

<a id="method-take_notices"></a>

```rust
pub fn take_notices(&mut self) -> Vec<(String, NoticeMark)>
```

The `take_notices` method returns the speaks waiting for the canvas and clears that queue.
The speaks waiting for the canvas. The queue is empty after this call.
It takes `notices` and returns those pairs. The other fields stay.

### speak

<a id="method-speak"></a>

```rust
fn speak(&mut self, name: &str, mark: NoticeMark)
```

The `speak` method appends a notice for each card `name` cites, except a card another excluded intent holds.
It reads `referenced_cards` for `name`. A card that `held_by_another` accepts is skipped. Each other card is appended with `mark`. The excluded flags and `edited` stay.

### held_by_another

<a id="method-held_by_another"></a>

```rust
fn held_by_another(&self, name: &str, card: &str) -> bool
```

The `held_by_another` method reports whether another excluded intent cites `card`.
It collects intents other than `name` whose excluded flag is set. It returns true when one of those intents cites `card`. No such card returns false. `self` is not changed.

### acts

<a id="method-acts"></a>

```rust
pub fn acts(&self) -> &[StoredAct]
```

The `acts` method returns the stored act rows.
It returns `acts` as a slice. `self` is not changed.

### update_words

<a id="method-update_words"></a>

```rust
pub fn update_words(&mut self, intent: &str, text: &str)
```

The `update_words` method replaces the meat on `intent` with the words in `text`.
Words split on spaces. Glue leaves. A stored color and a stored pin stay.
A missing intent returns and leaves the model. `text` is split on whitespace. Glue words are dropped. The lookup advances `edited`. The pin and the color are held aside, the meat list is cleared, and each kept word is stored with the referent `ref-` plus `intent`. The pin and the color are written back. Word maps, edges, and evidence stay.

### mood_live

<a id="method-mood_live"></a>

```rust
pub fn mood_live(&self) -> bool
```

The `mood_live` method reports whether the mood is live.
It returns `mood_live`. `self` is not changed.

### mood_aim

<a id="method-mood_aim"></a>

```rust
pub fn mood_aim(&self, name: &str) -> bool
```

The `mood_aim` method reports whether `name` is a current mood aim.
The compare ignores ASCII case. A match returns true. No match returns false. `self` is not changed.

### mood_spent

<a id="method-mood_spent"></a>

```rust
pub fn mood_spent(&self, name: &str) -> bool
```

The `mood_spent` method reports whether `name` is a spent mood aim.
The compare ignores ASCII case. A match returns true. No match returns false. `self` is not changed.

### mood_line

<a id="method-mood_line"></a>

```rust
pub fn mood_line(&self) -> &str
```

The `mood_line` method returns the stored mood line.
It returns `mood_line`. `self` is not changed.

### mood_aims

<a id="method-mood_aims"></a>

```rust
pub fn mood_aims(&self) -> &[String]
```

The `mood_aims` method returns the current mood aims.
It returns `mood_aims` as a slice, in stored order. `self` is not changed.

### mood_only

<a id="method-mood_only"></a>

```rust
pub fn mood_only(&self) -> bool
```

The `mood_only` method reports a graph that holds only bare mood seeds.
A graph that holds only bare mood seeds. An empty graph is not this case.
Meat, an edge, evidence, a carry, or a referent is a walked graph.
An empty intent list returns false. Stored evidence, carries, referents, or loose edges return false. An intent with meat or an edge returns false. An intent that is neither a mood aim nor spent returns false. A list that still holds one mood seed returns true. `self` is not changed.

### is_node

<a id="method-is_node"></a>

```rust
pub fn is_node(&self, name: &str) -> bool
```

The `is_node` method reports whether `name` is an intent or meat already on the graph.
An intent, or a meat word already tethered. A birth of that name stays meat.
It returns true when `name` is an intent, when `tether` holds it, or when `word_links` names it. Any other name returns false. It does not add an intent. `self` is not changed.

### drop_meat

<a id="method-drop_meat"></a>

```rust
pub fn drop_meat(&mut self, intent: &str, word: &str)
```

The `drop_meat` method removes one meat word from `intent`.
One meat word leaves the aim. The other words stay.
It asks `intent_mut` for `intent`, which advances `edited` even when the name is missing. A missing intent returns. Otherwise meat whose word is `word` is dropped from that intent. `word_intent` drops the row only when the word and the owner are this pair. When `word_referent` holds `word`, that surface is removed from its referent row, and the `word_referent` row is dropped. Other meat, other intents, and `word_links` stay. An emptied referent row stays.

### seat_mood

<a id="method-seat_mood"></a>

```rust
pub fn seat_mood(&mut self, aims: &[String], on: bool, line: &str)
```

The `seat_mood` method replaces the mood aims and seats them on the graph.
Seats the mood words. A live switch keeps each word as an intent.
A quiet switch disables a mood intent that is already painted.
A mood word that is not painted yet stays excluded.
`aims` is read in order. An empty aim is skipped. A later aim that matches an earlier one, ignoring ASCII case, is skipped. `edited` advances at the start. Each prior aim absent from that list is appended to `mood_spent` when it is not already spent, and `forget_intent` removes it when it is an intent. Spent names that the new list holds are then dropped. `mood_aims` becomes the new list. `mood_line` becomes `line` trimmed. `mood_live` becomes true only when `on` is set and the new list is not empty.
When `mood_turn` is set and `on` is clear, the aims are cleared, `mood_live` and `mood_new` are cleared, and the method returns. `mood_turn` stays set. Intents that are still in the new list are not removed, and they are not seated again.
Otherwise each aim that `mood_turn` holds back because it is not yet an intent is skipped, and a live mood marks the birth as fresh. Each other aim is added. A live mood passes it to `include` and clears `disabled` when that flag is set. A quiet mood sets `disabled` on a painted aim when the previous mood was live, the aim is already disabled, or the aim is not excluded. An aim that is already disabled is left disabled. Any other aim is passed to `exclude`.
After those aims, a live armed turn with a fresh aim sets `mood_new`. A live armed turn with no fresh aim clears `mood_turn` and `mood_new`. A turn that is not armed clears `mood_new`.

### forget_intent

<a id="method-forget_intent"></a>

```rust
fn forget_intent(&mut self, name: &str)
```

The `forget_intent` method removes the intent named `name`, including a pin, and the rows that belong to it.
Removes one intent, including a pin, and every edge that names it.
It clears `pinned` on that intent when the intent exists. The lookup advances `edited` even when `name` is missing. The intent is then dropped. Edges on other intents whose target is `name` are dropped. Loose edges whose source or target is `name` are dropped. Evidence and carries whose aim is `name` are dropped. `word_intent` drops rows whose owner is `name`. `word_links` drops rows whose end is `name`. Referent rows whose owner is `name` are dropped, and `word_referent` drops ids that no longer have a row. A `word_intent` row whose word is `name` and whose owner is another intent stays. A word link whose word is `name` and whose end is another intent stays. Mood aims, acts, and notices stay.

### arm_mood_turn

<a id="method-arm_mood_turn"></a>

```rust
pub fn arm_mood_turn(&mut self)
```

The `arm_mood_turn` method arms the next live mood seat.
A quiet Load arms the next live seat. The words stay off the graph until that turn.
It advances `edited`, sets `mood_turn`, and clears `mood_new`. The aims, the line, and the intents stay.

### mood_new

<a id="method-mood_new"></a>

```rust
pub fn mood_new(&self) -> bool
```

The `mood_new` method reports whether the live mood words are still waiting to be born.
True when the live mood words are still waiting for the next turn to birth them.
It returns `mood_new`. `self` is not changed.

### settle_mood_new

<a id="method-settle_mood_new"></a>

```rust
pub fn settle_mood_new(&mut self)
```

The `settle_mood_new` method clears the new-mood mark once every live aim is an intent.
Clears the new-mood mark once every live aim is an intent.
A birth that missed a word leaves the mark for the following turn.
A clear `mood_new` returns and leaves the flags. When every `mood_aims` entry is an intent, `mood_new` and `mood_turn` are cleared. A missing intent among those aims leaves both flags. No intent is added. `edited` stays.

### ignore_mood

<a id="method-ignore_mood"></a>

```rust
pub fn ignore_mood(&mut self)
```

The `ignore_mood` method drops the mood seat and leaves the stored graph rows.
Drops the mood seat. A graph load calls this before the stored rows pour.
The stored rows stay as they were saved. The call does not speak.
It advances `edited`. It clears `mood_aims`, `mood_spent`, and `mood_line`. It clears `mood_live`, `mood_new`, and `mood_turn`. Intents, edges, evidence, carries, and notices stay.

---

Copyright 2026 Clay Lambert. MIT License.
Generated by `rust_javadoc_md.py` from the Rust doc comments.
