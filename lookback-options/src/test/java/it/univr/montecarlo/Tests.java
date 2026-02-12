package it.univr.montecarlo;


import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleUnaryOperator;

import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.plot.XYPlot;
import org.jfree.chart.renderer.xy.XYLineAndShapeRenderer;
import org.jfree.data.xy.XYSeries;
import org.jfree.data.xy.XYSeriesCollection;

import it.univr.analyticprices.AnalyticPrices;
import net.finmath.exception.CalculationException;
import net.finmath.montecarlo.BrownianMotion;
import net.finmath.montecarlo.BrownianMotionFromMersenneRandomNumbers;
import net.finmath.montecarlo.IndependentIncrements;
import net.finmath.montecarlo.assetderivativevaluation.AssetModelMonteCarloSimulationModel;
import net.finmath.montecarlo.assetderivativevaluation.MonteCarloAssetModel;
import net.finmath.montecarlo.assetderivativevaluation.MonteCarloBlackScholesModel;
import net.finmath.montecarlo.assetderivativevaluation.models.BachelierModel;
import net.finmath.montecarlo.assetderivativevaluation.products.AbstractAssetMonteCarloProduct;
import net.finmath.montecarlo.model.ProcessModel;
import net.finmath.plots.PlotableFunction2D;
import net.finmath.stochastic.RandomVariable;
import net.finmath.time.TimeDiscretization;
import net.finmath.time.TimeDiscretizationFromArray;
import net.finmath.timeseries.TimeSeries;
import net.finmath.plots.Plot2D;
import net.finmath.plots.PlotableFunction2D;
import net.finmath.timeseries.TimeSeries;


public class Tests {

	public static void main(String[] args) throws CalculationException {
		//model parameters
		double spotPrice = 100.0;
		double riskFreeRate = 0.1;
		double volatility = 0.3;

		//option parameters
		double maturity = 1.0;		
		double strike = 100.0;
		int numberOfFixingsForDiscretelyMonitoredLookbacks = 100;


		//time discretization parameters
		int numberOfTimeSteps = 1000;
		double initialTime = 0.0;
		double timeStep = maturity / numberOfTimeSteps;
		TimeDiscretization times = new TimeDiscretizationFromArray(initialTime, numberOfTimeSteps, timeStep);
		
		
		
		double[] monitoringDates = new double[numberOfFixingsForDiscretelyMonitoredLookbacks + 1];
		for (int i = 0; i <= numberOfFixingsForDiscretelyMonitoredLookbacks; i++) {
		    monitoringDates[i] = i * maturity / numberOfFixingsForDiscretelyMonitoredLookbacks;
		}
	
		
		// Replace the call to the constructor with no arguments with the one you wrote.
		// Here you have to do it in such a way that the options are (approximations of) the continuously monitored ones 
		AbstractAssetMonteCarloProduct continuouslyMonitoredCallFixedStrike = new LookbackCallFixedStrike(maturity, strike, 0 );
		AbstractAssetMonteCarloProduct continuouslyMonitoredPutFixedStrike = new LookbackPutFixedStrike(maturity, strike, 0 );
		AbstractAssetMonteCarloProduct continuouslyMonitoredCallFloatingStrike = new LookbackCallFloatingStrike(maturity, 0);
		AbstractAssetMonteCarloProduct continuouslyMonitoredPutFloatingStrike = new LookbackPutFloatingStrike(maturity, 0);

		// Replace the call to the constructor with no arguments with the one you wrote.
		// Here you have to do it in such a way that the options are the discretely monitored ones 
		AbstractAssetMonteCarloProduct discretelyMonitoredCallFixedStrike = new LookbackCallFixedStrike(maturity, strike, monitoringDates, 0);
		AbstractAssetMonteCarloProduct discretelyMonitoredPutFixedStrike = new LookbackPutFixedStrike(maturity, strike, monitoringDates, 0);
		AbstractAssetMonteCarloProduct discretelyMonitoredCallFloatingStrike = new LookbackCallFloatingStrike(maturity, monitoringDates, 0 );
		AbstractAssetMonteCarloProduct discretelyMonitoredPutFloatingStrike = new LookbackPutFloatingStrike(maturity, monitoringDates, 0);
		
		//simulation parameters
		int numberOfPaths = 10000;
		int seed = 1897;
		
		//simulation construction
		BrownianMotion ourDriver = new BrownianMotionFromMersenneRandomNumbers(times, 1, numberOfPaths, seed);
		MonteCarloBlackScholesModel blackScholesProcess = new MonteCarloBlackScholesModel(spotPrice, riskFreeRate, volatility, ourDriver);

		
		//Monte-Carlo prices for continuously monitored options
		double mCPriceContinuouslyMonitoredCallFixed = continuouslyMonitoredCallFixedStrike.getValue(blackScholesProcess);
		double mCPriceContinuouslyMonitoredPutFixed = continuouslyMonitoredPutFixedStrike.getValue(blackScholesProcess);
		double mCPriceContinuouslyMonitoredCallFloating = continuouslyMonitoredCallFloatingStrike.getValue(blackScholesProcess);
		double mCPriceContinuouslyMonitoredPutFloating = continuouslyMonitoredPutFloatingStrike.getValue(blackScholesProcess);

		//Monte-Carlo prices for discretely monitored options
		double mCPriceDiscretelyMonitoredCallFixed = discretelyMonitoredCallFixedStrike.getValue(blackScholesProcess);
		double mCPriceDiscretelyMonitoredPutFixed = discretelyMonitoredPutFixedStrike.getValue(blackScholesProcess);
		double mCPriceDiscretelyMonitoredCallFloating = discretelyMonitoredCallFloatingStrike.getValue(blackScholesProcess);
		double mCPriceDiscretelyMonitoredPutFloating = discretelyMonitoredPutFloatingStrike.getValue(blackScholesProcess);

		
		//Analytic prices for continuously monitored options
		double analyticPriceContinuouslyMonitoredCallFloating = AnalyticPrices.continuouslyMonitoredLookbackCallFloatingStrike(spotPrice, riskFreeRate, volatility, maturity);
		double analyticPriceContinuouslyMonitoredPutFloating = AnalyticPrices.continuouslyMonitoredLookbackPutFloatingStrike(spotPrice, riskFreeRate, volatility, maturity);
		double analyticPriceContinuouslyMonitoredCallFixed = AnalyticPrices.continuouslyMonitoredLookbackCallFixedStrike(spotPrice, riskFreeRate, volatility, maturity, strike);
		double analyticPriceContinuouslyMonitoredPutFixed = AnalyticPrices.continuouslyMonitoredLookbackPutFixedStrike(spotPrice, riskFreeRate, volatility, maturity, strike);
		
		//Analytic prices for discretely monitored options (we write these method applied the formula)
		double approximatedBroadiePriceDiscretelyMonitoredCallFloating = AnalyticPrices.discretelyMonitoredLookbackCallFloatingStrike(spotPrice, riskFreeRate, volatility, maturity, numberOfFixingsForDiscretelyMonitoredLookbacks);
		double approximatedBroadiePriceDiscretelyMonitoredPutFloating = AnalyticPrices.discretelyMonitoredLookbackPutFloatingStrike(spotPrice, riskFreeRate, volatility, maturity, numberOfFixingsForDiscretelyMonitoredLookbacks);
		double approximatedBroadiePriceDiscretelyMonitoredCallFixed = AnalyticPrices.discretelyMonitoredLookbackCallFixedStrike(spotPrice, riskFreeRate, volatility, maturity, strike, numberOfFixingsForDiscretelyMonitoredLookbacks);
		double approximatedBroadiePriceDiscretelyMonitoredPutFixed = AnalyticPrices.discretelyMonitoredLookbackPutFixedStrike(spotPrice, riskFreeRate, volatility, maturity, strike, numberOfFixingsForDiscretelyMonitoredLookbacks);

		
		System.out.println("MC price of continuously monitored call with fixed strike: " + mCPriceContinuouslyMonitoredCallFixed);
		System.out.println("Analytic price of continuously monitored call with fixed strike: " + analyticPriceContinuouslyMonitoredCallFixed);
		System.out.println("MC price of discretely monitored call with fixed strike: " + mCPriceDiscretelyMonitoredCallFixed);
		System.out.println("Approximated Broadie price of discretely monitored call with fixed strike: " + approximatedBroadiePriceDiscretelyMonitoredCallFixed);
		
		System.out.println();
		
		System.out.println("MC price of continuously monitored put with fixed strike: " + mCPriceContinuouslyMonitoredPutFixed);
		System.out.println("Analytic price of continuously monitored put with fixed strike: " + analyticPriceContinuouslyMonitoredPutFixed);
		System.out.println("MC price of discretely monitored put with fixed strike: " + mCPriceDiscretelyMonitoredPutFixed);
		System.out.println("Approximated Broadie price of discretely monitored put with fixed strike: " + approximatedBroadiePriceDiscretelyMonitoredPutFixed);

		System.out.println();
		
		System.out.println("MC price of continuously monitored call with floating strike: " + mCPriceContinuouslyMonitoredCallFloating);
		System.out.println("Analytic price of continuously monitored call with floating strike: " + analyticPriceContinuouslyMonitoredCallFloating);
		System.out.println("MC price of discretely monitored call with floating strike: " + mCPriceDiscretelyMonitoredCallFloating);
		System.out.println("Approximated Broadie price of discretely monitored call with floating strike: " + approximatedBroadiePriceDiscretelyMonitoredCallFloating);

		System.out.println();
		
		System.out.println("MC price of continuously monitored put with floating strike: " + mCPriceContinuouslyMonitoredPutFloating);
		System.out.println("Analytic price of continuously monitored put with floating strike: " + analyticPriceContinuouslyMonitoredPutFloating);
		System.out.println("MC price of discretely monitored put with floating strike: " + mCPriceDiscretelyMonitoredPutFloating);
		System.out.println("Approximated Broadie price of discretely monitored put with floating strike: " + approximatedBroadiePriceDiscretelyMonitoredPutFloating);
		
		System.out.println();
		
		//we can repeate the test with another model (es. bachelier)
		ProcessModel ourModel = new BachelierModel(spotPrice, riskFreeRate, volatility);
		IndependentIncrements ourDriverBachelier = new BrownianMotionFromMersenneRandomNumbers( times, 1, numberOfPaths,seed);
		
		// we put together what we simulate and how
		AssetModelMonteCarloSimulationModel oursimulation = new MonteCarloAssetModel(ourModel, ourDriverBachelier);
		//	In this case, we will only report Monte Carlo prices, since analytical formulas are not available.
		// We do this with Lookback option with fixed strike 
		double mCPriceContinuouslyMonitoredCallFixedBachelier = continuouslyMonitoredCallFixedStrike.getValue(oursimulation);
		System.out.println("MC price of continuously monitored call with fixed strike UNDER BACHELIER MODEL IS: " + mCPriceContinuouslyMonitoredCallFixedBachelier);

		double mCPriceDiscretelyMonitoredCallFixedBachelier= discretelyMonitoredCallFixedStrike.getValue(oursimulation);
		System.out.println("MC price of discretely monitored call with fixed strike UNDER BACHELIER MODEL IS: " + mCPriceDiscretelyMonitoredCallFixedBachelier);
		
		System.out.println();
		
		
		int[] nFixingsArray = {50, 100, 200,500,1000};
		for(int nFixings : nFixingsArray) {
        
        // Build monitoring dates for this n
        double[] monitoringDatesN = new double[nFixings + 1];
        for(int i = 0; i <= nFixings; i++) {
            monitoringDatesN[i] = i * maturity / nFixings;
        }
   
	
        // Create product discretely monitored with nFixings date
        AbstractAssetMonteCarloProduct discLookbackN = 
        new LookbackCallFixedStrike(maturity, strike, monitoringDatesN, 0);
    
        // Calculate MC price
        double mcPriceN = discLookbackN.getValue(blackScholesProcess);
    
        double absError = Math.abs(mcPriceN - analyticPriceContinuouslyMonitoredCallFixed);
        double relError = absError / analyticPriceContinuouslyMonitoredCallFixed;
    
        // Print all 5 values
        System.out.printf("%8d\t%9.6f\t%12.6f\t%9.6f\t%9.4f%%\n",
        nFixings, mcPriceN, analyticPriceContinuouslyMonitoredCallFixed, absError, relError * 100);

		}
     /*
      * LOOKBACK PLOT - VISIBLE BLUE LINE
      */
     System.out.println("\n========================================");
     System.out.println("LOOKBACK COMPARISON PLOT");
     System.out.println("========================================\n");

     try {
         // Array for ANALYTICAL (BLUE) - 5 points per continuous line
         double[] analyticX = {50, 100, 200, 500, 1000};  
         
         double[] analyticY = {analyticPriceContinuouslyMonitoredCallFixed, 
                               analyticPriceContinuouslyMonitoredCallFixed,
                               analyticPriceContinuouslyMonitoredCallFixed,
                               analyticPriceContinuouslyMonitoredCallFixed,
                               analyticPriceContinuouslyMonitoredCallFixed};
         
         // Array for DISCLOOKBACKN (RED)
         double[] discX = {50, 100, 200, 500, 1000};
         double[] discY = new double[5];
         
         // Calculate discrete prices
         
         for(int i = 0; i < nFixingsArray.length; i++) {
             int nFixings = nFixingsArray[i];
             double[] monitoringDatesN = new double[nFixings + 1];
             for(int j = 0; j <= nFixings; j++) {
                 monitoringDatesN[j] = j * maturity / nFixings;
             }
             
             LookbackCallFixedStrike discLookbackN = 
                 new LookbackCallFixedStrike(maturity, strike, monitoringDatesN, 0);
             
             discY[i] = discLookbackN.getValue(blackScholesProcess);
         }
         
         // JFreeChart
         XYSeries analyticSeries = new XYSeries("Continuous Analytical (BLUE)");
         XYSeries discSeries = new XYSeries("Discrete Lookback (RED)");
         
         // BLUE line
         for(int i = 0; i < 5; i++) {
             analyticSeries.add(analyticX[i], analyticY[i]);
         }
         
         // RED line
         for(int i = 0; i < 5; i++) {
             discSeries.add(discX[i], discY[i]);
         }
         
         XYSeriesCollection dataset = new XYSeriesCollection();
         dataset.addSeries(analyticSeries);
         dataset.addSeries(discSeries);
         
         JFreeChart chart = ChartFactory.createXYLineChart(
             "Lookback Call Fixed Strike: Analytical vs Discrete",
             "Number of Fixings",
             "Price",
             dataset,
             PlotOrientation.VERTICAL,
             true, true, false
         );
         
         // Line graphics
         XYPlot plot = (XYPlot) chart.getPlot();
         XYLineAndShapeRenderer renderer = (XYLineAndShapeRenderer) plot.getRenderer();
         
         // BLUE
         renderer.setSeriesPaint(0, java.awt.Color.BLUE);
         renderer.setSeriesStroke(0, new java.awt.BasicStroke(4.0f));  
         renderer.setSeriesShapesVisible(0, true);  // punti visibili
         
         // RED
         renderer.setSeriesPaint(1, java.awt.Color.RED);
         renderer.setSeriesStroke(1, new java.awt.BasicStroke(3.0f));
         renderer.setSeriesShapesVisible(1, true);
         
         // LEGEND + GRID
         plot.setDomainGridlinePaint(java.awt.Color.LIGHT_GRAY);
         plot.setRangeGridlinePaint(java.awt.Color.LIGHT_GRAY);
         
         ChartPanel panel = new ChartPanel(chart);
         panel.setPreferredSize(new java.awt.Dimension(1000, 700));
         javax.swing.JFrame frame = new javax.swing.JFrame("Lookback: Analitico (BLU) vs Discreto (ROSSO)");
         frame.setDefaultCloseOperation(javax.swing.JFrame.DISPOSE_ON_CLOSE);
         frame.setContentPane(panel);
         frame.pack();
         frame.setLocationRelativeTo(null);
         frame.setVisible(true);
         
         System.out.println("LOOKBACK CHART CREATED - BLUE and RED VISIBLE!");
         
     } catch(Exception e) {
         System.err.println("Errore: " + e.getMessage());
         e.printStackTrace();
     }
     System.out.println("\n========================================");
     System.out.println("BONUS POINTS");
     System.out.println("========================================\n");
     
     //BONUS POINTS
     // Product with control variations (same parameters as the discrete product)
     LookbackCallFixedStrikeWithBSControlVariate callFixedWithCV =
             new LookbackCallFixedStrikeWithBSControlVariate(
                     maturity, strike, monitoringDates, 0);

     // Estimated value with control variables
     double mcPriceCallFixedWithCV = callFixedWithCV.getValue(blackScholesProcess);

     System.out.println();
     System.out.println("MC plain discretely monitored call fixed: " + mCPriceDiscretelyMonitoredCallFixed);
     System.out.println("MC with control variate (BS) call fixed: " + mcPriceCallFixedWithCV);
     
  // ===== Test variance reduction for discretely monitored call fixed =====

  // plain product
  LookbackCallFixedStrike plainCall =
          new LookbackCallFixedStrike(maturity, strike, monitoringDates, 0);

  // produced with control variations
  LookbackCallFixedStrikeWithBSControlVariate callWithCV =
          new LookbackCallFixedStrikeWithBSControlVariate(maturity, strike, monitoringDates, 0);

  // pathwise evaluations (RandomVariable contains all paths)
  RandomVariable plainValues = plainCall.getValue(0.0, blackScholesProcess);
  RandomVariable cvValues    = callWithCV.getValue(0.0, blackScholesProcess);

  // price estimates
  double plainMean = plainValues.getAverage();
  double cvMean    = cvValues.getAverage();

  // variances (on paths)
  double plainVar = plainValues.getVariance();
  double cvVar    = cvValues.getVariance();

  // variance reduction ratio
  double varianceReduction = plainVar / cvVar;

  System.out.println();
  System.out.println("Plain MC mean (discrete lookback call): " + plainMean);
  System.out.println("CV MC mean   (discrete lookback call): " + cvMean);
  System.out.println("Plain variance: " + plainVar);
  System.out.println("CV variance   : " + cvVar);
  System.out.println("Variance reduction factor (plainVar/cvVar): " + varianceReduction);
  System.out.println("The variance is reduced by about " +Math.sqrt(varianceReduction)+" times.");



	}
	
}