package io.github.wattmeter;

import android.content.Context;

/**
 * Human-readable charge protocol. OPLUS reports charge_type in the battery
 * log and a separate fast_chg_type; voocchg_ing is set for non-VOOC fast
 * chargers too, so it must not be used as proof of VOOC.
 */
final class ChargeProtocol {

    private ChargeProtocol() {
    }

    static String text(Context c, RootReader.Vendor v) {
        if (v == null) return null;
        int label;
        switch (v.chargeType) {
            case 13: label = R.string.proto_vooc; break;
            case 14: label = R.string.proto_supervooc; break;
            case 8: label = R.string.proto_pps; break;
            case 6:
            case 7:
            case 9: label = R.string.proto_pd; break;
            case 11:
            case 12: label = R.string.proto_qc; break;
            case 15: label = R.string.proto_ufcs; break;
            case 1:
            case 2:
            case 3:
            case 4:
            case 5: label = R.string.proto_usb; break;
            default:
                if (v.fastType > 0 || v.vooc == 1) {
                    label = R.string.proto_fast;
                } else {
                    return null;
                }
        }
        String name = c.getString(label);
        if (v.busMv > 0) {
            return c.getString(R.string.proto_bus, name, v.busMv / 1000.0);
        }
        return name;
    }
}
