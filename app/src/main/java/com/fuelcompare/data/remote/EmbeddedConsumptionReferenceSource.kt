package com.fuelcompare.data.remote

import com.fuelcompare.data.model.FuelType

/**
 * Fuente de consumos de referencia embebida.
 *
 * Contiene consumos medios aproximados (L/100 km) de modelos populares en España.
 * Los valores son de referencia y SIEMPRE editables por el usuario.
 *
 * Sirve como base funcional mientras no haya una API pública estable de Spritmonitor.
 * Para conectar una fuente pública real, basta con implementar [ConsumptionReferenceSource]
 * y cambiar el binding en [com.fuelcompare.di.AppModule].
 */
class EmbeddedConsumptionReferenceSource : ConsumptionReferenceSource {

    private val references: List<ConsumptionReference> = listOf(
        // Citroën
        ConsumptionReference("Citroën C-Elysée 1.2 PureTech", FuelType.GASOLINE_95, 6.8, 5.8, 7.8, 90, "https://www.spritmonitor.de/"),
        ConsumptionReference("Citroën C-Elysée 1.6 VTi", FuelType.GASOLINE_95, 7.33, 6.3, 8.3, 110, "https://www.spritmonitor.de/"),
        ConsumptionReference("Citroën C-Elysée 1.6 BlueHDi", FuelType.DIESEL_A, 4.5, 3.8, 5.2, 120, "https://www.spritmonitor.de/"),
        ConsumptionReference("Citroën C-Elysée 1.6 VTi GLP", FuelType.GLP, 8.2, 7.0, 9.5, 40, "https://www.spritmonitor.de/"),
        ConsumptionReference("Citroën C3 1.2 PureTech", FuelType.GASOLINE_95, 5.2, 4.4, 6.1, 200, "https://www.spritmonitor.de/"),
        ConsumptionReference("Citroën C4 Picasso 1.6 BlueHDi", FuelType.DIESEL_A, 5.1, 4.3, 6.0, 90, "https://www.spritmonitor.de/"),
        // Seat
        ConsumptionReference("Seat Ibiza 1.0 TSI", FuelType.GASOLINE_95, 5.3, 4.5, 6.2, 180, "https://www.spritmonitor.de/"),
        ConsumptionReference("Seat León 2.0 TDI", FuelType.DIESEL_A, 5.0, 4.2, 5.9, 150, "https://www.spritmonitor.de/"),
        ConsumptionReference("Seat Arona 1.0 TSI", FuelType.GASOLINE_95, 5.6, 4.7, 6.5, 110, "https://www.spritmonitor.de/"),
        // Volkswagen
        ConsumptionReference("Volkswagen Golf 1.5 TSI", FuelType.GASOLINE_95, 5.8, 4.9, 6.7, 220, "https://www.spritmonitor.de/"),
        ConsumptionReference("Volkswagen Golf 2.0 TDI", FuelType.DIESEL_A, 4.9, 4.1, 5.7, 190, "https://www.spritmonitor.de/"),
        ConsumptionReference("Volkswagen Polo 1.0 TSI", FuelType.GASOLINE_95, 5.1, 4.3, 5.9, 160, "https://www.spritmonitor.de/"),
        // FC-020: Passat añadido para que la búsqueda "volkswagen passat" tenga resultados.
        // FC-021: revisiones separadas por generación/año; el año se guarda al elegirla.
        ConsumptionReference("Volkswagen Passat B8 1.6 TDI 120 CV", FuelType.DIESEL_A, 4.6, 3.9, 5.4, 120, "https://www.spritmonitor.de/", year = 2016),
        ConsumptionReference("Volkswagen Passat B7 2.0 TDI 140 CV", FuelType.DIESEL_A, 5.2, 4.4, 6.1, 130, "https://www.spritmonitor.de/", year = 2012),
        ConsumptionReference("Volkswagen Passat B8 2.0 TDI 150 CV", FuelType.DIESEL_A, 5.1, 4.3, 6.0, 180, "https://www.spritmonitor.de/", year = 2016),
        ConsumptionReference("Volkswagen Passat B8 2.0 TDI 190 CV", FuelType.DIESEL_A, 5.6, 4.7, 6.5, 70, "https://www.spritmonitor.de/", year = 2017),
        ConsumptionReference("Volkswagen Passat B8 1.4 TSI 150 CV", FuelType.GASOLINE_95, 6.5, 5.6, 7.4, 90, "https://www.spritmonitor.de/", year = 2016),
        ConsumptionReference("Volkswagen Passat B8 1.5 TSI 150 CV", FuelType.GASOLINE_95, 6.2, 5.3, 7.1, 60, "https://www.spritmonitor.de/", year = 2020),
        ConsumptionReference("Volkswagen Passat B8 2.0 TSI 220 CV", FuelType.GASOLINE_95, 7.9, 6.8, 9.0, 40, "https://www.spritmonitor.de/", year = 2017),
        // Toyota
        ConsumptionReference("Toyota Corolla 1.8 Hybrid", FuelType.GASOLINE_95, 4.8, 4.1, 5.5, 140, "https://www.spritmonitor.de/"),
        ConsumptionReference("Toyota Yaris 1.5 Hybrid", FuelType.GASOLINE_95, 4.4, 3.7, 5.1, 130, "https://www.spritmonitor.de/"),
        ConsumptionReference("Toyota C-HR 1.8 Hybrid", FuelType.GASOLINE_95, 5.2, 4.4, 6.0, 100, "https://www.spritmonitor.de/"),
        // Renault
        ConsumptionReference("Renault Clio 1.0 TCe", FuelType.GASOLINE_95, 5.4, 4.6, 6.3, 170, "https://www.spritmonitor.de/"),
        ConsumptionReference("Renault Captur 1.5 Blue dCi", FuelType.DIESEL_A, 4.7, 4.0, 5.4, 95, "https://www.spritmonitor.de/"),
        // Peugeot
        ConsumptionReference("Peugeot 208 1.5 BlueHDi", FuelType.DIESEL_A, 4.3, 3.6, 5.0, 85, "https://www.spritmonitor.de/"),
        ConsumptionReference("Peugeot 3008 1.2 PureTech", FuelType.GASOLINE_95, 5.7, 4.8, 6.6, 115, "https://www.spritmonitor.de/"),
        // BMW
        ConsumptionReference("BMW Serie 3 320d", FuelType.DIESEL_A, 5.3, 4.4, 6.2, 130, "https://www.spritmonitor.de/"),
        ConsumptionReference("BMW Serie 1 118i", FuelType.GASOLINE_95, 6.1, 5.1, 7.1, 90, "https://www.spritmonitor.de/"),
        // Mercedes
        ConsumptionReference("Mercedes Clase C C220d", FuelType.DIESEL_A, 5.5, 4.6, 6.4, 80, "https://www.spritmonitor.de/"),
        ConsumptionReference("Mercedes Clase A A180", FuelType.GASOLINE_95, 6.0, 5.0, 7.0, 70, "https://www.spritmonitor.de/"),
        // Audi
        ConsumptionReference("Audi A3 30 TDI", FuelType.DIESEL_A, 4.8, 4.0, 5.6, 75, "https://www.spritmonitor.de/"),
        ConsumptionReference("Audi A3 30 TFSI", FuelType.GASOLINE_95, 5.9, 5.0, 6.8, 65, "https://www.spritmonitor.de/"),
        // Ford
        ConsumptionReference("Ford Focus 1.5 EcoBlue", FuelType.DIESEL_A, 4.7, 3.9, 5.5, 80, "https://www.spritmonitor.de/"),
        ConsumptionReference("Ford Fiesta 1.0 EcoBoost", FuelType.GASOLINE_95, 5.2, 4.4, 6.0, 95, "https://www.spritmonitor.de/"),
        // Opel
        ConsumptionReference("Opel Corsa 1.2 Turbo", FuelType.GASOLINE_95, 5.5, 4.6, 6.4, 70, "https://www.spritmonitor.de/"),
        ConsumptionReference("Opel Corsa 1.5 Turbo D", FuelType.DIESEL_A, 4.6, 3.9, 5.3, 60, "https://www.spritmonitor.de/"),
        ConsumptionReference("Opel Corsa 1.2 Turbo GLP", FuelType.GLP, 8.0, 6.8, 9.2, 35, "https://www.spritmonitor.de/"),
        ConsumptionReference("Opel Mokka 1.2 Turbo", FuelType.GASOLINE_95, 5.8, 4.9, 6.7, 55, "https://www.spritmonitor.de/"),
        // Nissan
        ConsumptionReference("Nissan Qashqai 1.3 DIG-T", FuelType.GASOLINE_95, 6.1, 5.1, 7.1, 100, "https://www.spritmonitor.de/"),
        ConsumptionReference("Nissan Juke 1.0 DIG-T", FuelType.GASOLINE_95, 5.7, 4.8, 6.6, 70, "https://www.spritmonitor.de/"),
        // Kia
        ConsumptionReference("Kia Ceed 1.6 CRDi", FuelType.DIESEL_A, 4.9, 4.1, 5.7, 85, "https://www.spritmonitor.de/"),
        ConsumptionReference("Kia Sportage 1.6 T-GDi", FuelType.GASOLINE_95, 6.5, 5.5, 7.5, 90, "https://www.spritmonitor.de/"),
        // Hyundai
        ConsumptionReference("Hyundai Accent 1.4", FuelType.GASOLINE_95, 6.5, 5.5, 7.5, 90, "https://www.spritmonitor.de/"),
        ConsumptionReference("Hyundai Accent 1.5 CRDi", FuelType.DIESEL_A, 4.8, 4.0, 5.6, 60, "https://www.spritmonitor.de/"),
        ConsumptionReference("Hyundai i30 1.6 CRDi", FuelType.DIESEL_A, 4.8, 4.0, 5.6, 75, "https://www.spritmonitor.de/"),
        ConsumptionReference("Hyundai Tucson 1.6 T-GDi", FuelType.GASOLINE_95, 6.4, 5.4, 7.4, 80, "https://www.spritmonitor.de/"),
        // Dacia
        ConsumptionReference("Dacia Sandero 1.0 ECO-G", FuelType.GASOLINE_95, 5.9, 5.0, 6.8, 60, "https://www.spritmonitor.de/"),
        ConsumptionReference("Dacia Duster 1.5 Blue dCi", FuelType.DIESEL_A, 5.2, 4.4, 6.0, 55, "https://www.spritmonitor.de/"),
        // Honda
        ConsumptionReference("Honda Civic 1.5 VTEC", FuelType.GASOLINE_95, 5.9, 5.0, 6.8, 50, "https://www.spritmonitor.de/"),
        ConsumptionReference("Honda CR-V 1.5 VTEC Turbo", FuelType.GASOLINE_95, 6.8, 5.7, 7.9, 45, "https://www.spritmonitor.de/"),
        // Volvo
        ConsumptionReference("Volvo XC40 T3", FuelType.GASOLINE_95, 6.6, 5.5, 7.7, 40, "https://www.spritmonitor.de/"),
        ConsumptionReference("Volvo V40 D2", FuelType.DIESEL_A, 4.7, 3.9, 5.5, 35, "https://www.spritmonitor.de/"),
        // Mazda
        ConsumptionReference("Mazda 3 2.0 Skyactiv-G", FuelType.GASOLINE_95, 6.0, 5.1, 6.9, 50, "https://www.spritmonitor.de/"),
        ConsumptionReference("Mazda CX-5 2.2 Skyactiv-D", FuelType.DIESEL_A, 5.4, 4.5, 6.3, 40, "https://www.spritmonitor.de/"),
        // Mini
        ConsumptionReference("Mini Cooper 1.5", FuelType.GASOLINE_95, 5.6, 4.7, 6.5, 30, "https://www.spritmonitor.de/"),
        // Jeep
        ConsumptionReference("Jeep Renegade 1.6 MultiJet", FuelType.DIESEL_A, 5.6, 4.7, 6.5, 35, "https://www.spritmonitor.de/"),
        // Fiat
        ConsumptionReference("Fiat 500 1.0 Hybrid", FuelType.GASOLINE_95, 5.1, 4.3, 5.9, 25, "https://www.spritmonitor.de/"),
        // Alfa Romeo
        ConsumptionReference("Alfa Romeo Giulietta 1.6 JTDM", FuelType.DIESEL_A, 5.0, 4.2, 5.8, 20, "https://www.spritmonitor.de/"),
        // Lancia
        ConsumptionReference("Lancia Ypsilon 1.2", FuelType.GASOLINE_95, 5.3, 4.5, 6.1, 15, "https://www.spritmonitor.de/"),
    )

    // FC-020: búsqueda por palabras en cualquier orden ("volkswagen passat").
    // FC-021: también busca por año ("passat 2016").
    override suspend fun search(query: String): List<ConsumptionReference> {
        return references.filter { ref ->
            ref.matchesReferenceQuery(query)
        }.take(20)
    }
}
