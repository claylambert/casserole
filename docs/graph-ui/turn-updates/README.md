# Turn updates

A sealed turn is a turn the canvas has finished. When the graph already holds rows, that turn sends an update to the model so the picture stays current without a second press of Load. The send returns at once. You do not wait. The request is sent at the moment the turn finishes.

A build that is still running has not ended. Turns that finish faster than that build wait in a queue. The queued turns update when the build ends.

The inspector foot shows the waiting count. The line reads "pending updates: " and the count. A count of zero hides the row. The hidden row is the ordinary picture. When Enable Graph is off, the window does not ask. That picture is the grey Graph tab in [The Graph tab](../the-graph-tab/README.md). An empty graph still waits for Load. That picture is [Load](../load/README.md).

| |
| --- |
| <h2>Sealed turn</h2><br><br>![The newest sealed turn on the graph is highlighted.](images/trn-01-sealed_130.png)<br><br>The newest sealed turn on the graph is highlighted. A sealed turn is a turn the canvas has finished. A graph that already holds rows takes that turn. The send returns at once. You do not wait. The picture takes the turn into the intents that are already drawn. Enable Graph is on. The build has finished. A finished build is a build that has ended. The request is sent at once. |
| <h2>Pending updates</h2><br><br>![The pending row is highlighted.](images/trn-02-pending_130.png)<br><br>The pending row is highlighted. The model is still building the picture. The build has not ended. The inspector foot shows "pending updates: " and the count. The count is the number of sealed turns waiting for that build to end. The row stays under the scrolling list. A count of zero hides the row. The queued turns update when the build ends. |
