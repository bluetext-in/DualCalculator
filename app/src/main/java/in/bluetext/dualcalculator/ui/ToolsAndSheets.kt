package `in`.bluetext.dualcalculator.ui

enum class ToolCategory { FINANCE, CONVERTER }

enum class ToolKind(val emoji: String, val title: String, val subtitle: String, val category: ToolCategory) {
    GST("🧾", "GST, Tax & Margin", "Add/remove GST & retail markup", ToolCategory.FINANCE),
    EMI("🏦", "Loan & EMI", "Monthly EMI & total interest", ToolCategory.FINANCE),
    MORTGAGE("🏠", "Mortgage", "Down payment & amortization", ToolCategory.FINANCE),
    INTEREST("📈", "Simple & Compound Interest", "Principal, rate & tenure", ToolCategory.FINANCE),
    DISCOUNT("🏷️", "Discount, Tax & Tip", "Tax and tip on discounted price", ToolCategory.FINANCE),
    CURRENCY("💱", "Currency Converter", "INR, USD, EUR, GBP, AED", ToolCategory.CONVERTER),
    UNIT("📏", "Unit Converter", "Weight, length, volume & area", ToolCategory.CONVERTER),
    DATE_AGE("📅", "Date & Age", "Days between dates", ToolCategory.CONVERTER),
    TIP("🍽️", "Tip & Bill Splitter", "Split totals per person", ToolCategory.CONVERTER),
    PROFIT_MARGIN("💰", "Profit & Margin", "Cost vs selling price & markup", ToolCategory.FINANCE),
    UNIT_PRICE("🛒", "Unit Price", "Compare price per kg/L/piece", ToolCategory.FINANCE),
    SALARY("💼", "Salary & Hourly Pay", "Daily/monthly pay calculator", ToolCategory.FINANCE),
    FUEL_COST("⛽", "Fuel Cost", "Trip distance, mileage & cost", ToolCategory.CONVERTER),
    BMI("⚖️", "BMI Calculator", "Body Mass Index & category", ToolCategory.CONVERTER),
    SIP("📊", "SIP Calculator", "Monthly mutual fund future value", ToolCategory.FINANCE),
    ROI("💹", "ROI Calculator", "Return on investment %", ToolCategory.FINANCE),
    INFLATION("🎈", "Inflation Calculator", "Future purchasing power", ToolCategory.FINANCE),
    CREDIT_CARD("💳", "Credit Card Payoff", "Months to pay off balance", ToolCategory.FINANCE),
    BMR_TDEE("🔥", "BMR & TDEE", "Daily resting & active calories", ToolCategory.CONVERTER),
    ELECTRICITY("⚡", "Electricity Bill", "Watts, hours & tariff cost", ToolCategory.CONVERTER),
    QUADRATIC("📐", "Quadratic Solver", "Solve ax² + bx + c = 0", ToolCategory.CONVERTER),
    ASPECT_RATIO("🖥️", "Aspect Ratio", "Simplify width × height ratio", ToolCategory.CONVERTER)
}
