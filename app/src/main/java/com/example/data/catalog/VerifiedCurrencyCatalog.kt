package com.example.data.catalog

import com.example.data.model.CurrencyReference

/**
 * Authoritative verified central bank currency reference entries.
 * Only verified, publicly documented security features are included.
 */
object VerifiedCurrencyCatalog {

    val defaultCurrencies: List<CurrencyReference> = listOf(
        CurrencyReference(
            id = "HTG",
            code = "HTG",
            name = "Haitian Gourde",
            country = "Haiti",
            issuingAuthority = "Banque de la République d'Haïti (BRH)",
            officialGuideUrl = "https://www.brh.ht",
            denominations = listOf("10", "25", "50", "100", "250", "500", "1000"),
            seriesNotes = "Circulating cotton-substrate and hybrid/polymer notes issued by BRH honoring Haitian historical figures and landmarks.",
            visibleFeatures = listOf(
                "Intaglio portrait and guilloche background patterns with sharp fine-line clarity",
                "See-through registration device (front and back shapes align precisely when backlit)",
                "Windowed or embedded security thread with micro-text visible in bright light",
                "Watermark portrait and electrotype numeral visible when held up to transmitted light",
                "Dual-style or ascending serial number typography with consistent spacing"
            ),
            physicalTestsRequired = listOf(
                "Tactile check: Feel raised intaglio ink on main portrait, BRH title, and corner numerals",
                "Ultraviolet (365nm UV) check: Verify dull paper background and fluorescent thread/fibers",
                "Transmitted light check: Inspect watermark tonal gradation behind a light source"
            ),
            region = "Caribbean",
            active = true,
            createdBy = "verified_central_bank"
        ),
        CurrencyReference(
            id = "USD",
            code = "USD",
            name = "US Dollar",
            country = "United States",
            issuingAuthority = "Board of Governors of the Federal Reserve System / BEP",
            officialGuideUrl = "https://www.uscurrency.gov",
            denominations = listOf("1", "2", "5", "10", "20", "50", "100"),
            seriesNotes = "Cotton-linen blend Federal Reserve Notes; $5–$100 feature redesigned color palettes and enhanced security features ($100 NextGen 2013+ series).",
            visibleFeatures = listOf(
                "3D Blue Security Ribbon ($100): Woven ribbon with bells and '100's that shift when tilted",
                "Color-shifting ink ($10, $20, $50, $100): Lower-right numeral shifts copper-to-green (and Bell in the Inkwell on $100)",
                "Microprinting around portrait collar, denomination numerals, and border lines",
                "Portrait watermark matching the printed historical figure ($5–$100) when backlit",
                "Embedded vertical security thread inscribed with denomination ($5–$100)"
            ),
            physicalTestsRequired = listOf(
                "Tactile feel: Distinctive cotton-linen paper crispness and raised intaglio printing on shoulders and borders",
                "UV light test: Vertical security thread glows specific colors per denomination ($5 blue, $10 orange, $20 green, $50 yellow, $100 pink)",
                "Magnetic ink & infrared sensors: Authentic Federal Reserve Notes use specialized magnetic and IR-absorbing inks"
            ),
            region = "North America",
            active = true,
            createdBy = "verified_central_bank"
        ),
        CurrencyReference(
            id = "EUR",
            code = "EUR",
            name = "Euro",
            country = "Eurozone (20 EU Member States)",
            issuingAuthority = "European Central Bank (ECB)",
            officialGuideUrl = "https://www.ecb.europa.eu/euro/banknotes",
            denominations = listOf("5", "10", "20", "50", "100", "200"),
            seriesNotes = "Europa series cotton-fiber banknotes featuring 'Feel, Look, Tilt' multi-level security architecture.",
            visibleFeatures = listOf(
                "Emerald number (bottom left): Shiny numeral displays a light effect moving up/down and shifts emerald green to deep blue",
                "Hologram stripe / satellite hologram (€100, €200): Shows Europa portrait, € symbols, and architectural motif",
                "Portrait window (€20–€200): Transparent window in the upper hologram reveals Europa portrait when backlit",
                "Microprint lettering sharp under magnification in architectural motifs",
                "Portrait watermark and security thread visible against light"
            ),
            physicalTestsRequired = listOf(
                "Feel test: Crisp, firm cotton paper with raised tactile lines along left and right edges",
                "UV & UV-C inspection: Paper stays dark while stars, fibers, and central motifs glow in specific colors",
                "Infrared camera check: Only specific parts of the front design remain visible under IR illumination"
            ),
            region = "Europe",
            active = true,
            createdBy = "verified_central_bank"
        ),
        CurrencyReference(
            id = "CAD",
            code = "CAD",
            name = "Canadian Dollar",
            country = "Canada",
            issuingAuthority = "Bank of Canada",
            officialGuideUrl = "https://www.bankofcanada.ca/banknotes",
            denominations = listOf("5", "10", "20", "50", "100"),
            seriesNotes = "Frontiers polymer substrate banknotes (plus vertical $10 Viola Desmond note) with transparent holographic windows.",
            visibleFeatures = listOf(
                "Large transparent polymer window with metallic portrait matching main portrait and color-shifting building",
                "Frosted maple leaf window with hidden numeral visible under a point light source",
                "Fine-line background engraving and microprinted numbers around the window",
                "Metallic border details and crisp polymer edge transparency"
            ),
            physicalTestsRequired = listOf(
                "Tactile check: Smooth polymer substrate combined with raised ink on large numeral, shoulders, and 'Bank of Canada'",
                "Point-light diffraction test: Holding a small bright light behind the maple leaf window projects the denomination",
                "UV fluorescence test: Hidden text and motifs glow under ultraviolet light"
            ),
            region = "North America",
            active = true,
            createdBy = "verified_central_bank"
        ),
        CurrencyReference(
            id = "GBP",
            code = "GBP",
            name = "British Pound Sterling",
            country = "United Kingdom",
            issuingAuthority = "Bank of England",
            officialGuideUrl = "https://www.bankofengland.co.uk/banknotes",
            denominations = listOf("5", "10", "20", "50"),
            seriesNotes = "Polymer series banknotes issued by the Bank of England featuring multi-tone metallic foils and clear windows.",
            visibleFeatures = listOf(
                "Large see-through window with portrait and metallic foil border changing color on tilt",
                "Hologram patch that switches between the denomination number and the word 'Pounds'",
                "3D metallic crown foil above the window (£5/£10) and gold/green foil patches (£20/£50)",
                "Sharp microlettering beneath the monarch portrait"
            ),
            physicalTestsRequired = listOf(
                "Tactile feel: Smooth flexible polymer with raised ink on 'Bank of England' lettering and corner numerals",
                "UV light verification: Bright red and green denomination numeral appears on front under 365nm UV",
                "Magnification check: Inspect crisp micro-text and ultra-fine dot matrices"
            ),
            region = "Europe",
            active = true,
            createdBy = "verified_central_bank"
        ),
        CurrencyReference(
            id = "DOP",
            code = "DOP",
            name = "Dominican Peso",
            country = "Dominican Republic",
            issuingAuthority = "Banco Central de la República Dominicana",
            officialGuideUrl = "https://www.bancentral.gov.do",
            denominations = listOf("50", "100", "200", "500", "1000", "2000"),
            seriesNotes = "Cotton and polymer-hybrid denominations featuring Dominican founding figures and national monuments.",
            visibleFeatures = listOf(
                "Optically variable ink / magnetic rolling-bar security motif shifting color on tilt",
                "Windowed metallic security thread woven into the substrate",
                "Watermark of Juan Pablo Duarte (or corresponding figure) and denomination numeral",
                "See-through registration emblem aligning front and back"
            ),
            physicalTestsRequired = listOf(
                "Tactile check: Raised intaglio ink on portrait, issuing bank title, and numerals",
                "UV fluorescence test: Security fibers and serial/emblem elements glow under UV light",
                "Transmitted light test: Confirm watermark depth and continuous embedded thread"
            ),
            region = "Caribbean",
            active = true,
            createdBy = "verified_central_bank"
        ),
        CurrencyReference(
            id = "CHF",
            code = "CHF",
            name = "Swiss Franc",
            country = "Switzerland",
            issuingAuthority = "Swiss National Bank (SNB)",
            officialGuideUrl = "https://www.snb.ch",
            denominations = listOf("10", "20", "50", "100", "200", "1000"),
            seriesNotes = "9th Series Durasafe three-layer cotton-polymer-cotton composite banknotes.",
            visibleFeatures = listOf(
                "Color-shifting globe motif on the front with golden movement arc",
                "Transparent Swiss Cross window cut through the composite substrate",
                "Shimmering security strip carrying the map of Switzerland and numeral",
                "Microperforated Swiss Cross visible when held up to light"
            ),
            physicalTestsRequired = listOf(
                "Tactile relief on the main numeral and vertical edge markings",
                "UV light verification revealing glowing Swiss geography and security fibers",
                "Infrared ink inspection on front and reverse motifs"
            ),
            region = "Europe",
            active = true,
            createdBy = "verified_central_bank"
        ),
        CurrencyReference(
            id = "JPY",
            code = "JPY",
            name = "Japanese Yen",
            country = "Japan",
            issuingAuthority = "Bank of Japan (BOJ)",
            officialGuideUrl = "https://www.boj.or.jp",
            denominations = listOf("1000", "5000", "10000"),
            seriesNotes = "2024 Series featuring 3D rotating portrait holograms alongside circulating 2004 Series notes.",
            visibleFeatures = listOf(
                "3D hologram stripe/patch (2024 Series) where the portrait visibly rotates with viewing angle",
                "High-definition portrait watermark with surrounding vertical bar patterns",
                "Latent image numerals appearing when tilted at a shallow angle",
                "Pearl ink shimmering bands along left and right edges"
            ),
            physicalTestsRequired = listOf(
                "Tactile check: Distinct raised intaglio print and universal tactile corner marks",
                "UV light check: Official seal and fluorescent security fibers glow under UV",
                "Infrared absorption check on denomination numerals and portrait lines"
            ),
            region = "Asia",
            active = true,
            createdBy = "verified_central_bank"
        )
    )
}
