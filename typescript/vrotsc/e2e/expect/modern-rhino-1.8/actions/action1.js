/**
 * @return {Any}
 */
(function () {
    var exports = {};
    let values = [1, 2, 3, 4];
    const spread = [...values, 5];
    const found = spread.find(value => value > 3);
    const included = spread.includes(4);
    const label = `found=${found}, included=${included}`;
    const set = new Set();
    set.add(1);
    set.add(2);
    set.forEach(value => console.log(`${label}:${value}`));
    Object.assign({}, { label, found, included });
    return exports;
});
