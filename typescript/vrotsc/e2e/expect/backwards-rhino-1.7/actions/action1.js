/**
 * @return {Any}
 */
(function () {
    var __global = System.getContext() || (function () {
        return this;
    }).call(null);
    var VROES = __global.__VROES || (__global.__VROES = System.getModule("com.vmware.pscoe.library.ecmascript").VROES()), exports = {};
    var Set = VROES.Set;
    var values = [1, 2, 3, 4];
    var spread = VROES.Shims.spreadArrays(values, [5]);
    var found = VROES.Shims.arrayFind(spread, function (value) { return value > 3; });
    var included = VROES.Shims.arrayIncludes(spread, 4);
    var label = "found=".concat(found, ", included=").concat(included);
    var set = new Set();
    set.add(1);
    set.add(2);
    set.forEach(function (value) { return console.log("".concat(label, ":").concat(value)); });
    VROES.Shims.objectAssign({}, { label: label, found: found, included: included });
    return exports;
});
