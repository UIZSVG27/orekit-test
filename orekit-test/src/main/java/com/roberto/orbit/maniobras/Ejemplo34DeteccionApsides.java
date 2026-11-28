package com.roberto.orbit.maniobras;

import org.orekit.frames.Frame;
import org.orekit.frames.FramesFactory;
import org.orekit.orbits.KeplerianOrbit;
import org.orekit.orbits.PositionAngleType;
import org.orekit.time.AbsoluteDate;
import org.orekit.time.TimeScalesFactory;
import org.orekit.utils.Constants;

import com.roberto.orbit.util.OrekitConfig;

public class Ejemplo34DeteccionApsides {

	public static void main(String[] args) {

		OrekitConfig.inicializar();
		
		System.out.println("Ejemplo34 - Detección de ápsides");

		// =====================================================
		// 1. ELEMENTOS ORBITALES
		// =====================================================

		double a = 10_000_000.0; // Semieje mayor (m)
		double e = 0.2; // Excentricidad
		double i = Math.toRadians(30); // Inclinación (rad)

		double pa = 0.0; // Argumento del perigeo (rad)
		double raan = 0.0; // Ascensión recta del nodo ascendente (rad)
		double TA = 0.0; // Anomalía verdadera (rad)

		// =====================================================
		// 2. SISTEMA DE REFERENCIA
		// =====================================================

		Frame frame = FramesFactory.getEME2000();
		// =====================================================
		// 3. FECHA INICIAL
		// =====================================================

		AbsoluteDate date = new AbsoluteDate(2026, 1, 1, 12, 0, 0.0, TimeScalesFactory.getUTC());

		// =====================================================
		// 4. PARÁMETRO GRAVITACIONAL TERRESTRE
		// =====================================================

		double mu = Constants.WGS84_EARTH_MU; // m³/s²

		// ========================================================
		// 5. CONSTRUCCIÓN DE LA ÓRBITA KEPLERIANA
		// ========================================================

		KeplerianOrbit orbita = new KeplerianOrbit(a, e, i, pa, raan, TA, PositionAngleType.TRUE, frame, date, mu);
		
		// ========================================================
		// 6. CÁLCULO DEL PERÍODO ORBITAL
		// ========================================================

		double T = orbita.getKeplerianPeriod();

		System.out.printf("Periodo orbital: %.2f s%n", T);
		System.out.printf("Periodo orbital: %.2f min%n", T / 60.0);
	}
}