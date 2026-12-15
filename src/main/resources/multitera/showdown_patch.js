// MultiTera: runtime patch for the Showdown simulator used by Cobblemon.
// Lifts the "one Terastallization per battle" rule. Applied once per JS context.
(function () {
  const g = globalThis;
  const state = g.__multiTera || (g.__multiTera = {
    patched: false,
    players: new Set(),
    config: { enabled: true, maxPerBattle: 6, sameTurn: true, playersOnly: true }
  });

  g.__multiTeraSetConfig = function (json) {
    const parsed = typeof json === "string" ? JSON.parse(json) : json;
    state.config = Object.assign({}, state.config, parsed);
  };
  g.__multiTeraAddPlayer = function (uuid) {
    state.players.add(String(uuid));
  };

  if (state.patched) return "already-patched";

  const BattleActions = require("./sim/battle-actions").BattleActions;
  const Side = require("./sim/side").Side;

  function applies(side) {
    const c = state.config;
    if (!c.enabled || !side) return false;
    if (c.playersOnly && !state.players.has(String(side.name))) return false;
    return true;
  }

  function limit() {
    const max = Number(state.config.maxPerBattle);
    return !max || max <= 0 ? Infinity : max;
  }

  function used(side) {
    return side.multiTeraUsed || 0;
  }

  const originalTerastallize = BattleActions.prototype.terastallize;
  BattleActions.prototype.terastallize = function (pokemon) {
    const side = pokemon && pokemon.side;
    if (!applies(side)) return originalTerastallize.apply(this, arguments);

    // Remember who could still Terastallize before the original code locks the whole team.
    const before = side.pokemon.map((p) => p.canTerastallize);
    const result = originalTerastallize.apply(this, arguments);
    side.multiTeraUsed = used(side) + 1;

    if (used(side) < limit()) {
      side.pokemon.forEach((p, i) => {
        if (p !== pokemon && !p.terastallized && p.canTerastallize == null && before[i]) {
          p.canTerastallize = before[i];
        }
      });
    }
    return result;
  };

  const originalChooseMove = Side.prototype.chooseMove;
  Side.prototype.chooseMove = function (moveText, targetLoc, event) {
    if (event !== "terastallize" || !applies(this)) {
      return originalChooseMove.apply(this, arguments);
    }

    const pending = this.choice.actions.filter((a) => a.terastallize).length;
    const overLimit = used(this) + pending >= limit();
    const sameTurnBlocked = pending > 0 && !state.config.sameTurn;

    if (overLimit || sameTurnBlocked) {
      // Keep the move, drop the Terastallization instead of failing the whole choice.
      return originalChooseMove.call(this, moveText, targetLoc, "");
    }

    const previous = this.choice.terastallize;
    this.choice.terastallize = false;
    try {
      return originalChooseMove.call(this, moveText, targetLoc, event);
    } finally {
      this.choice.terastallize = previous || this.choice.terastallize;
    }
  };

  state.patched = true;
  return "patched";
})();
