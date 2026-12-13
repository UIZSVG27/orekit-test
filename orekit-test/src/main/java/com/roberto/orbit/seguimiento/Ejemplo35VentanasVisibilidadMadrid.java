package com.roberto.orbit.seguimiento;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.hipparchus.geometry.euclidean.threed.Vector3D;
import org.hipparchus.ode.events.Action;
import org.orekit.bodies.GeodeticPoint;
import org.orekit.bodies.OneAxisEllipsoid;
import org.orekit.frames.Frame;
import org.orekit.frames.FramesFactory;
import org.orekit.frames.TopocentricFrame;
import org.orekit.orbits.KeplerianOrbit;
import org.orekit.orbits.PositionAngleType;
import org.orekit.propagation.analytical.KeplerianPropagator;
import org.orekit.propagation.events.ElevationDetector;
import org.orekit.time.AbsoluteDate;
import org.orekit.time.TimeScale;
import org.orekit.time.TimeScalesFactory;
import org.orekit.utils.Constants;
import org.orekit.utils.IERSConventions;

import com.roberto.orbit.util.OrekitConfig;

public class Ejemplo35VentanasVisibilidadMadrid {

	public static void main(String[] args) {
		// ----------------------------------------------------
		// 1. Inicialización de Orekit
		// ----------------------------------------------------

		OrekitConfig.inicializar();

		// ----------------------------------------------------
		// 2. Fecha
		// ----------------------------------------------------

		TimeScale utc = TimeScalesFactory.getUTC();

		AbsoluteDate fechaInicial = new AbsoluteDate(2024, 1, 1, 12, 0, 0.0, utc);

		// ----------------------------------------------------
		// 3. Sistemas de referencia
		// ----------------------------------------------------

		Frame eme2000 = FramesFactory.getEME2000();

		Frame itrf = FramesFactory.getITRF(IERSConventions.IERS_2010, true);

		// ----------------------------------------------------
		// 4. Elementos orbitales
		// ----------------------------------------------------

		double a = 7_000_000.0;
		double e = 0.001;
		double i = Math.toRadians(51.6);

		double argumentoPerigeo = Math.toRadians(0.0);
		double raan = Math.toRadians(0.0);
		double anomaliaVerdadera = Math.toRadians(0.0);

		double mu = Constants.WGS84_EARTH_MU;

		// ----------------------------------------------------
		// 5. Crear la órbita en EME2000
		// ----------------------------------------------------

		KeplerianOrbit orbita = new KeplerianOrbit(a, e, i, argumentoPerigeo, raan, anomaliaVerdadera,
				PositionAngleType.TRUE, eme2000, fechaInicial, mu);

		OneAxisEllipsoid tierra = new OneAxisEllipsoid(Constants.WGS84_EARTH_EQUATORIAL_RADIUS,
				Constants.WGS84_EARTH_FLATTENING, itrf);

		GeodeticPoint madrid = new GeodeticPoint(Math.toRadians(40.4168), // latitud
				Math.toRadians(-3.7038), // longitud
				667.0 // altura en metros
		);

		TopocentricFrame madridFrame = new TopocentricFrame(tierra, madrid, "Madrid");
		Vector3D posicion            = orbita.getPVCoordinates().getPosition();
		double azimut    = madridFrame.getAzimuth(posicion, eme2000, fechaInicial);
		double elevacion = madridFrame.getElevation(posicion, eme2000, fechaInicial);
		double distancia = madridFrame.getRange(posicion, eme2000, fechaInicial);

		// ----------------------------------------------------
		System.out.println();
		System.out.println("OBSERVACIÓN DESDE MADRID");
		System.out.println("------------------------");
 		System.out.printf("|Azimut:    %.3f grados%n", Math.toDegrees(azimut));
		System.out.printf("|Elevación: %.3f grados%n", Math.toDegrees(elevacion));
		System.out.printf("|Distancia: %.3f km%n"    , distancia / 1000.0);
		System.out.println("------------------------");
		// ----------------------------------------------------
		// 8. PROPAGADOR ORBITAL
		// ----------------------------------------------------

		KeplerianPropagator propagador = new KeplerianPropagator(orbita);
		// ----------------------------------------------------
		// 9. DETECTOR DE ELEVACIÓN
		// ----------------------------------------------------

		ElevationDetector detector = new ElevationDetector(madridFrame)
		        .withConstantElevation(Math.toRadians(5.0))
		        .withMaxCheck(60.0);
		
		//Por encima o por debajo de 5º no se considera válido
		
		// ----------------------------------------------------
		// 10. IDENTIFICACION DE AOS Y LOS
		// ----------------------------------------------------
		// Lista para almacenar los instantes AOS
		
		List<AbsoluteDate> fechasAOS = new ArrayList<>();
		List<AbsoluteDate> fechasLOS = new ArrayList<>();

		detector = detector.withHandler((estado, evento, increasing) -> {
			double azimutEvento = madridFrame.getAzimuth(
			        estado.getPVCoordinates().getPosition(),
			        estado.getFrame(),
			        estado.getDate());
			
			if (increasing) {
				fechasAOS.add(estado.getDate());
				System.out.printf("AOS: %s - Azimut: %.2f grados%n",estado.getDate(), Math.toDegrees(azimutEvento));
			} else {
				fechasLOS.add(estado.getDate());
				System.out.printf("LOS: %s - Azimut: %.2f grados%n",estado.getDate(), Math.toDegrees(azimutEvento));
			}

			return Action.CONTINUE;
		});
		
		// ----------------------------------------------------
		// 11. REGISTRO DEL DETECTOR
		// ----------------------------------------------------

		propagador.addEventDetector(detector);
		// ----------------------------------------------------
		// 12. PROPAGACION DURANTE 24 HORAS
		// ----------------------------------------------------

		AbsoluteDate fechaFinal = fechaInicial.shiftedBy(24 * 3600.0);
		propagador.propagate(fechaFinal);
		
		// ----------------------------------------------------
		// 13. ANÁLISIS DE LAS VENTANAS DE VISIBILIDAD
		// ----------------------------------------------------
		double tiempoTotal = 0.0; //Inicialización
		double elevacionMaximaGlobal = Double.NEGATIVE_INFINITY;
		List<String> lineasCSV = new ArrayList<>();
		lineasCSV.add("Paso;AOS_UTC;LOS_UTC;Duracion_min;Elevacion_max_grados");
		for (int indicePaso = 0; indicePaso < fechasAOS.size(); indicePaso++) {

		    AbsoluteDate aos       = fechasAOS.get(indicePaso);
		    AbsoluteDate los       = fechasLOS.get(indicePaso);
		    double duracion        = los.durationFrom(aos);
		    double elevacionMaxima = Double.NEGATIVE_INFINITY;
		    for (double segundos = 0.0; segundos < duracion; segundos += 10.0) {

		        // Aquí calcularemos la elevación del satélite
		    	AbsoluteDate instante    = aos.shiftedBy(segundos);
		    	Vector3D posicionMuestra = orbita.getPVCoordinates(instante, eme2000).getPosition();
		    	double elevacionMuestra = madridFrame.getElevation(posicionMuestra, eme2000, instante); //ELEV
		    	elevacionMaxima = Math.max(elevacionMaxima, elevacionMuestra);
		    }// for interior
		   
		    tiempoTotal += duracion;
		    System.out.printf("Paso %d: %.2f minutos - Elevacion maxima: %.2f grados%n",
		            indicePaso + 1, duracion / 60.0, Math.toDegrees(elevacionMaxima));//+1 porque se empieza en 0
	        elevacionMaximaGlobal = Math.max(elevacionMaximaGlobal, elevacionMaxima);
	        // Se inserta en la lista para el CSV
	        String linea = String.format(
	        	    "%d;%s;%s;%.2f;%.2f",
	        	    indicePaso + 1,
	        	    aos,
	        	    los,
	        	    duracion / 60.0,
	        	    Math.toDegrees(elevacionMaxima)
	        	);

	        	lineasCSV.add(linea);
	        	// Se inserta en la lista para el CSV
	    
		}//for exterior
		System.out.println("Numero de lineas CSV: " + lineasCSV.size());// Número de líneas
		Path rutaCSV = Path.of("contactos_madrid.csv");
		try {
		    Files.write(rutaCSV, lineasCSV);
		} catch (IOException error) {
		    System.out.println("Error al escribir CSV: " + error.getMessage());
		}
		System.out.printf("Tiempo total de contacto: %.2f minutos%n",tiempoTotal / 60.0);
		System.out.printf("Elevacion maxima global: %.2f grados%n",
		        Math.toDegrees(elevacionMaximaGlobal));
	}

}
