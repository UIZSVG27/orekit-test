package com.roberto.orbit.maniobras;

import org.hipparchus.ode.events.Action;
import org.orekit.frames.Frame;
import org.orekit.frames.FramesFactory;
import org.orekit.orbits.KeplerianOrbit;
import org.orekit.orbits.PositionAngleType;
import org.orekit.propagation.SpacecraftState;
import org.orekit.propagation.analytical.KeplerianPropagator;
import org.orekit.propagation.events.ApsideDetector;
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
		
        // ========================================================
		// 7. PROPAGADOR KEPLERIANO
		// ========================================================

		KeplerianPropagator propagador = new KeplerianPropagator(orbita);

		// Fecha del primer apogeo
		AbsoluteDate fechaDestino = date.shiftedBy(T / 2.0);

		// Propagación hasta el apogeo
		SpacecraftState estado = propagador.propagate(fechaDestino);
		double radioKm = estado.getPVCoordinates().getPosition().getNorm() / 1000.0;
		double velocidadKmS = estado.getPVCoordinates().getVelocity().getNorm() / 1000.0;

		System.out.printf("Radio en apogeo: %.2f km%n", radioKm);
		System.out.printf("Velocidad en apogeo: %.3f km/s%n", velocidadKmS);
		
		// =============================================
		// 8. DETECTOR DE APSIDES
		// =============================================

		ApsideDetector detector = new ApsideDetector(orbita);//crea el detector.
		detector = detector
				.withHandler((state, eventDetector, increasing) -> increasing ? Action.CONTINUE : Action.STOP);
		//establece qué hacer al encontrar un ápside.
		propagador.addEventDetector(detector); //conecta el detector al propagador.

		// =============================================		
		// 9. BUSQUEDA AUTOMATICA DEL PRIMER APOGEO
		// =============================================
		SpacecraftState estadoEvento = propagador.propagate(date.shiftedBy(T));//arranca el propagador 
		//calcula cuántos segundos han transcurrido desde el inicio hasta el evento.		
		double tiempoEvento = estadoEvento.getDate().durationFrom(date);		
		System.out.printf("Apogeo detectado a los %.2f s%n", tiempoEvento); 

	}
}