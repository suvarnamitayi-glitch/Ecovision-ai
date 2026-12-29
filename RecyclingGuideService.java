package com.ecovision.service;

import com.ecovision.dto.RecyclingGuideDto;
import com.ecovision.entity.EWasteCategory;
import org.springframework.stereotype.Service;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Provides domain-accurate, actionable e-waste recycling, safety, and material recovery
 * recommendations for all five EcoVision AI categories.
 */
@Service
public class RecyclingGuideService {

    private final Map<EWasteCategory, RecyclingGuideDto> guides = new EnumMap<>(EWasteCategory.class);

    public RecyclingGuideService() {
        guides.put(EWasteCategory.MOBILE_PHONES, new RecyclingGuideDto(
                EWasteCategory.MOBILE_PHONES.name(),
                EWasteCategory.MOBILE_PHONES.getDisplayName(),
                EWasteCategory.MOBILE_PHONES.getSlug(),
                EWasteCategory.MOBILE_PHONES.getIcon(),
                EWasteCategory.MOBILE_PHONES.getAccentColor(),
                "Smartphones and mobile devices contain high-value precious metals alongside lithium-ion batteries that require safe extraction before shredding.",
                "High",
                "danger",
                List.of("Lithium-ion battery electrolyte", "Lead (solder traces)", "Brominated flame retardants", "Trace arsenic and cadmium"),
                List.of("Gold (camera & logic board)", "Silver & palladium", "Copper wiring", "Cobalt & lithium", "Aluminum/glass casing"),
                List.of(
                        "Back up contacts, photos, and app data to encrypted cloud or local storage.",
                        "Sign out of Apple ID / Google accounts and perform a full factory data reset.",
                        "Remove SIM cards, microSD memory cards, and protective cases.",
                        "Do not puncture or crush swollen batteries—keep them cool and upright."
                ),
                List.of(
                        "Drop off at an authorized e-waste collection kiosk or manufacturer trade-in program.",
                        "If functional, consider certified refurbishment or donation to extend device life.",
                        "Separate removable batteries into a dedicated battery collection bin."
                ),
                "Authorized E-Waste Recycler (CPCB/EPA Certified) or OEM Take-Back Center",
                "Recycling 1 smartphone recovers usable metals and avoids ~15–20 kg of raw ore mining and landfill toxin leakage.",
                "16.5"
        ));

        guides.put(EWasteCategory.BATTERIES, new RecyclingGuideDto(
                EWasteCategory.BATTERIES.name(),
                EWasteCategory.BATTERIES.getDisplayName(),
                EWasteCategory.BATTERIES.getSlug(),
                EWasteCategory.BATTERIES.getIcon(),
                EWasteCategory.BATTERIES.getAccentColor(),
                "Household alkaline, NiMH, lead-acid, and lithium-ion batteries pose fire and soil contamination risks if disposed of in municipal trash.",
                "Critical",
                "danger",
                List.of("Lithium salts & flammable organic solvents", "Lead & sulfuric acid", "Nickel & cadmium", "Zinc/manganese oxide leaks"),
                List.of("Cobalt & nickel", "Lithium carbonate", "Copper & steel casings", "Manganese & zinc"),
                List.of(
                        "Tape over exposed battery terminals with clear non-conductive tape to prevent short circuits.",
                        "Keep damaged, leaking, or swollen cells inside a sealed non-metallic bag with dry sand or absorbent.",
                        "Sort by chemistry where possible (alkaline AA/AAA vs. Li-ion vs. 9V vs. button cells).",
                        "Never incinerate, crush, or place batteries inside standard curbside recycling bins."
                ),
                List.of(
                        "Deliver to dedicated battery drop-off boxes at electronics retailers, campuses, or municipal hazmat centers.",
                        "Route damaged Li-ion cells directly to a specialized hazardous-waste facility.",
                        "Prefer rechargeable NiMH/Li-ion cells to minimize single-use battery waste."
                ),
                "Certified Battery Recycling Hub or Municipal Household Hazardous Waste (HHW) Facility",
                "Proper battery recycling prevents heavy metals from leaching into groundwater and recovers up to 90% of critical metals.",
                "8.2"
        ));

        guides.put(EWasteCategory.COMPUTERS_LAPTOPS, new RecyclingGuideDto(
                EWasteCategory.COMPUTERS_LAPTOPS.name(),
                EWasteCategory.COMPUTERS_LAPTOPS.getDisplayName(),
                EWasteCategory.COMPUTERS_LAPTOPS.getSlug(),
                EWasteCategory.COMPUTERS_LAPTOPS.getIcon(),
                EWasteCategory.COMPUTERS_LAPTOPS.getAccentColor(),
                "Laptops, desktops, and monitors are rich in recyclable aluminum, steel, copper, and silicon, but contain regulated batteries and display backlights.",
                "High",
                "warning",
                List.of("Lithium-ion battery packs", "Lead in older solder/CRT glass", "Mercury (older CCFL LCD backlights)", "Flame-retardant plastics"),
                List.of("Aluminum & steel chassis", "Copper heat pipes & transformers", "Gold & silver (motherboard)", "Recyclable polycarbonate & ABS plastics"),
                List.of(
                        "Back up important files and securely wipe HDD/SSD storage using NIST-grade erasure or physical destruction.",
                        "Remove detachable battery packs and handle them as separate hazardous cells.",
                        "Keep power adapters, cables, and peripherals bundled as Electronic Accessories.",
                        "Avoid cracking LCD/CRT glass panels to prevent dust and chemical exposure."
                ),
                List.of(
                        "Schedule a certified IT Asset Disposition (ITAD) pickup or municipal e-waste drive.",
                        "Donate working laptops after wiping data to schools, NGOs, or digital literacy programs.",
                        "Send broken units for automated dismantling and material recovery."
                ),
                "Certified ITAD / E-Waste Dismantler or Manufacturer Recycling Program",
                "Refurbishing or recycling a single laptop saves roughly 120–150 kg of manufacturing CO₂e compared to producing a new unit.",
                "48.0"
        ));

        guides.put(EWasteCategory.CIRCUIT_BOARDS, new RecyclingGuideDto(
                EWasteCategory.CIRCUIT_BOARDS.name(),
                EWasteCategory.CIRCUIT_BOARDS.getDisplayName(),
                EWasteCategory.CIRCUIT_BOARDS.getSlug(),
                EWasteCategory.CIRCUIT_BOARDS.getIcon(),
                EWasteCategory.CIRCUIT_BOARDS.getAccentColor(),
                "Printed circuit boards (PCBs) contain the highest concentration of recoverable precious metals in e-waste, alongside hazardous lead solder and resin dust.",
                "High",
                "warning",
                List.of("Lead-tin solder", "Brominated flame retardants (FR-4)", "Beryllium & antimony compounds", "Electrolytic capacitor fluids"),
                List.of("Gold (edge connectors & bond wires)", "Copper traces & ground planes", "Silver, palladium & platinum", "Tin & silicon chips"),
                List.of(
                        "Handle boards carefully with gloves to avoid sharp solder pins and fiberglass splinters.",
                        "Remove coin-cell CMOS batteries and large cooling fans before handing over.",
                        "Never attempt backyard acid leaching or open burning—fumes are highly toxic (dioxins).",
                        "Store boards dry in rigid cardboard boxes or anti-static sleeves."
                ),
                List.of(
                        "Hand over to licensed PCB hydrometallurgical or pyrometallurgical recyclers.",
                        "Separate high-grade server/RAM/CPU boards from low-grade power supply boards when sorting bulk waste.",
                        "Use institutional/university hazardous e-waste collection programs for lab scrap."
                ),
                "Licensed Precious-Metal E-Waste Refiner / Industrial PCB Recycler",
                "Urban mining 1 ton of circuit boards yields significantly more gold than 1 ton of mined ore while slashing mining emissions.",
                "24.5"
        ));

        guides.put(EWasteCategory.ELECTRONIC_ACCESSORIES, new RecyclingGuideDto(
                EWasteCategory.ELECTRONIC_ACCESSORIES.name(),
                EWasteCategory.ELECTRONIC_ACCESSORIES.getDisplayName(),
                EWasteCategory.ELECTRONIC_ACCESSORIES.getSlug(),
                EWasteCategory.ELECTRONIC_ACCESSORIES.getIcon(),
                EWasteCategory.ELECTRONIC_ACCESSORIES.getAccentColor(),
                "Headphones, mice, chargers, cables, remotes, and adapters account for a massive share of small e-waste and contain recoverable copper and small batteries.",
                "Medium",
                "success",
                List.of("Tiny integrated Li-ion cells (wireless earbuds/mice)", "PVC wire insulation additives", "Lead/nickel plating in connectors"),
                List.of("High-purity copper wire", "Neodymium magnets (speakers/headphones)", "Recyclable ABS plastics", "Small PCB gold traces"),
                List.of(
                        "Coil cables neatly and secure them with recyclable paper ties rather than cutting open insulation.",
                        "Remove replaceable AA/AAA batteries from wireless mice, keyboards, and remote controls.",
                        "Flag wireless headphones or earbuds that contain built-in lithium batteries so recyclers segregate them.",
                        "Test working chargers and USB cables before recycling—they can often be reused or donated."
                ),
                List.of(
                        "Deposit in small e-waste drop-off bins at electronics stores, offices, or campus collection points.",
                        "Bundle accessories together during neighborhood or corporate e-waste drives.",
                        "Never place electronics in regular plastic/metal curbside recycling bins (cables jam sorting machinery)."
                ),
                "Retail E-Waste Drop-Off Bin or Local Municipal E-Waste Collection Drive",
                "Diverting small accessories recovers clean copper wiring and prevents tangled plastics and mini-batteries from contaminating landfills.",
                "4.8"
        ));
    }

    public RecyclingGuideDto getGuide(EWasteCategory category) {
        return guides.get(category);
    }

    public List<RecyclingGuideDto> getAllGuides() {
        return List.of(
                guides.get(EWasteCategory.MOBILE_PHONES),
                guides.get(EWasteCategory.BATTERIES),
                guides.get(EWasteCategory.COMPUTERS_LAPTOPS),
                guides.get(EWasteCategory.CIRCUIT_BOARDS),
                guides.get(EWasteCategory.ELECTRONIC_ACCESSORIES)
        );
    }

    public double getEstimatedCo2SavedKg(EWasteCategory category) {
        RecyclingGuideDto g = guides.get(category);
        if (g == null) return 5.0;
        try {
            return Double.parseDouble(g.getCo2SavedEstimateKg());
        } catch (NumberFormatException e) {
            return 5.0;
        }
    }
}
