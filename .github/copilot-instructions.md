# Repository Instructions

## Analyzing Complex Monolith Logic

- For analysis that spans modules, follows an end-to-end flow, or depends on
  relationships that are hard to establish with a local lookup, use the
  repository's Graphify skill before drawing conclusions. Invoke the `graphify`
  skill and follow its instructions.
- First check whether `graphify-out/graph.json` exists. If it does, query that
  graph for the relevant flow or relationships. Do not rebuild an existing graph
  for an analysis question.
- If no graph exists, use the Graphify skill to build one before analyzing
  complicated monolith behavior. Do not substitute guesses or a partial text
  search for the required graph-based analysis.
- Use ordinary code search for simple, localized questions that do not require
  tracing logic across modules.
- Verify important graph findings against the referenced source files and line
  locations. Treat inferred or ambiguous graph relationships as unconfirmed
  until source evidence supports them.
- Keep the analysis scoped to the question. Do not modify application code or
  regenerate the graph unless the user asks for implementation or graph
  maintenance.
