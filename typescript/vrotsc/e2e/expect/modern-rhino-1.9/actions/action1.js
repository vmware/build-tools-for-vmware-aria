/**
 * @return {Any}
 */
(function () {
    var exports = {};
    const values = [1, 2, 3];
    const extra = { four: 4, five: 5 };
    const combined = { ...extra, values: [...values, 4] };
    const entries = Object.entries(combined);
    entries.forEach(([key, value]) => {
        console.log(`${key}=${JSON.stringify(value)}`);
    });
    return exports;
});
