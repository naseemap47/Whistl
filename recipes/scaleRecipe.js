// Scales a recipe based on the amount of chicken the user has (in grams).
// Works in plain JS, React, React Native, Node. Rename to .ts and add types if needed.

const FRACTIONS = { 0.125: "⅛", 0.25: "¼", 0.5: "½", 0.75: "¾" };

function roundTo(value, step) {
  return Math.max(step, Math.round(value / step) * step);
}

// 1.25 -> "1¼", 0.5 -> "½", 3 -> "3"
export function formatAmount(n) {
  const whole = Math.floor(n + 1e-9);
  const frac = Math.round((n - whole) * 8) / 8;
  if (frac === 0) return String(whole);
  if (frac === 1) return String(whole + 1);
  const f = FRACTIONS[frac] || frac.toString().slice(1);
  return whole > 0 ? `${whole}${f}` : f;
}

function formatWithUnit(amount, unit) {
  return unit ? `${formatAmount(amount)} ${unit}` : formatAmount(amount);
}

// options.tbspToTsp: true -> show every tablespoon amount in teaspoons (1 tbsp = 3 tsp)
export function scaleRecipe(recipe, chickenGrams, options = {}) {
  const { tbspToTsp = false } = options;
  const { amount: baseGrams, minAmount, maxAmount } = recipe.baseChicken;
  const factor = chickenGrams / baseGrams;

  const ingredients = recipe.ingredients.map((ing) => {
    if (ing.isBase) {
      const grams = Math.round(chickenGrams / 5) * 5;
      return { ...ing, scaledAmount: grams, display: `${grams} g` };
    }
    let raw = ing.amount * factor;
    let unit = ing.unit;
    let step = ing.roundTo || 0.25;
    if (tbspToTsp && unit === "tbsp") {
      raw *= 3; // convert before rounding so we don't round twice
      unit = "tsp";
      step = 0.25;
    }
    const scaledAmount = roundTo(raw, step);
    return { ...ing, unit, scaledAmount, display: formatWithUnit(scaledAmount, unit) };
  });

  // Lookup for step placeholders: {oil}, {salt_1}, ...
  const byId = Object.fromEntries(ingredients.map((i) => [i.id, i]));

  // Combined salt (salt_1 + salt_2) for the "total salt" placeholder
  const saltTotal = ingredients
    .filter((i) => i.group === "salt")
    .reduce((sum, i) => sum + i.scaledAmount, 0);
  const tokens = { salt_total: formatWithUnit(saltTotal, "tsp") };

  const render = (text) =>
    text.replace(/\{(\w+)\}/g, (_, id) => tokens[id] ?? byId[id]?.display ?? "");

  const steps = recipe.steps.map((s) => ({
    ...s,
    text: render(s.text),
    tip: s.tip ? render(s.tip) : undefined,
  }));

  // Optional: merge ingredients that share a group (e.g. salt) for the shopping-list view
  const grouped = [];
  const seen = new Set();
  for (const ing of ingredients) {
    if (ing.group) {
      if (seen.has(ing.group)) continue;
      seen.add(ing.group);
      grouped.push({ name: ing.name, display: tokens[`${ing.group}_total`] });
    } else {
      grouped.push({ name: ing.name, display: ing.display, note: ing.note });
    }
  }

  return {
    factor,
    outOfRange: chickenGrams < minAmount || chickenGrams > maxAmount,
    ingredients, // full list (salt_1 / salt_2 separate)
    shoppingList: grouped, // salt merged into one line
    steps, // text with scaled amounts filled in
  };
}

// Example:
// import recipe from "./chicken_curry_recipe.json";
// const result = scaleRecipe(recipe, 800);   // user has 800 g chicken
// const inTsp  = scaleRecipe(recipe, 800, { tbspToTsp: true }); // tablespoons shown as teaspoons
// result.shoppingList.forEach(i => console.log(i.display, i.name));
// result.steps.forEach(s => console.log(s.title, "-", s.text));
