import assert from 'node:assert/strict';
import fs from 'node:fs';
import vm from 'node:vm';

const html = fs.readFileSync(new URL('./index.html', import.meta.url), 'utf8');
const start = html.indexOf('function calcProfitMargin(');
const end = html.indexOf('function calcAspectRatio(');
const blockEnd = html.indexOf('\n}', end) + 2;
assert.ok(start > 0 && blockEnd > start, 'Could not locate pure math block in web/index.html');

const ctx = {};
vm.runInNewContext(html.slice(start, blockEnd), ctx);

const approx = (actual, expected, eps = 1e-6) => {
  assert.ok(Math.abs(actual - expected) <= eps, `Expected ${expected}, got ${actual}`);
};

// 1. Profit & Margin (500, 650)
const pm = ctx.calcProfitMargin(500, 650);
assert.equal(pm.profit, 150);
approx(pm.markup, 30);
approx(pm.margin, 23.0769230769);

// 2. Unit Price (240, 1.5)
assert.equal(ctx.calcUnitPrice(240, 1.5).perUnit, 160);

// 3. Salary (500, 26)
assert.equal(ctx.calcSalary(500, 26).total, 13000);

// 4. Fuel Cost (120, 18, 105)
assert.equal(ctx.calcFuelCost(120, 18, 105).cost, 700);

// 5. BMI (70, 172)
const bmi = ctx.calcBmi(70, 172);
approx(bmi.bmi, 23.6614386155);
assert.equal(bmi.category, 'Normal');

// 6. SIP (5000, 12, 10)
approx(ctx.calcSip(5000, 12, 10).fv, 1161695.3822854136, 1e-2);

// 7. ROI (10000, 13500)
assert.equal(ctx.calcRoi(10000, 13500).roi, 35);

// 8. Inflation (100000, 6, 10)
approx(ctx.calcInflation(100000, 6, 10).fv, 179084.7696542855, 1e-4);

// 9. Credit Card Payoff (50000, 36, 3000)
assert.equal(ctx.calcCreditCardPayoff(50000, 36, 3000).months, 24);
assert.equal(ctx.calcCreditCardPayoff(50000, 36, 1000).tooLow, true);

// 10. BMR & TDEE (70, 172, 28)
const bmr = ctx.calcBmrTdee(70, 172, 28);
assert.equal(bmr.tdee, 2542);
assert.equal(bmr.bmr, 1640);

// 11. Electricity (1500, 5, 8)
assert.equal(ctx.calcElectricity(1500, 5, 8).cost, 1800);

// 12. Quadratic (1, -5, 6)
const q = ctx.calcQuadratic(1, -5, 6);
assert.equal(q.valid, true);
assert.equal(q.x1, 3);
assert.equal(q.x2, 2);
assert.equal(ctx.calcQuadratic(0, -5, 6).aZero, true);
assert.equal(ctx.calcQuadratic(1, 2, 5).valid, false);

// 13. Aspect Ratio (1920, 1080)
assert.equal(ctx.calcAspectRatio(1920, 1080).ratio, '16:9');

console.log('All 13 web tool parity tests passed.');
