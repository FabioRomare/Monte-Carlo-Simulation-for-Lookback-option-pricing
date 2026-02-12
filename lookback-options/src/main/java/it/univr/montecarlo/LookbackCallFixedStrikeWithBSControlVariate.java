package it.univr.montecarlo;

import net.finmath.exception.CalculationException;
import net.finmath.montecarlo.assetderivativevaluation.AssetModelMonteCarloSimulationModel;
import net.finmath.montecarlo.assetderivativevaluation.MonteCarloAssetModel;
import net.finmath.montecarlo.assetderivativevaluation.models.BlackScholesModel;
import net.finmath.montecarlo.assetderivativevaluation.products.AbstractAssetMonteCarloProduct;
import net.finmath.stochastic.RandomVariable;
import it.univr.analyticprices.AnalyticPrices;



public class LookbackCallFixedStrikeWithBSControlVariate extends AbstractAssetMonteCarloProduct {
	
	
	private final double maturity;
	private final double strike;
	private final double[] monitoringDates;
	private final int underlyingIndex;

	public LookbackCallFixedStrikeWithBSControlVariate(
	            double maturity, double strike, double[] monitoringDates, int underlyingIndex) {
	      this.maturity = maturity;
	      this.strike = strike;
	      this.monitoringDates = monitoringDates.clone();
	      this.underlyingIndex = underlyingIndex;
	 }

	 public LookbackCallFixedStrikeWithBSControlVariate(
	            double maturity, double strike, double[] monitoringDates) {
	        this(maturity, strike, monitoringDates, 0);
	  }

	  @Override
	  public RandomVariable getValue(double evaluationTime, AssetModelMonteCarloSimulationModel model)
	        throws CalculationException {

	        // 1) 1) Standard Monte Carlo: discrete lookback (reuse existing class)
	        LookbackCallFixedStrike plainLookback =
	                new LookbackCallFixedStrike(maturity, strike, monitoringDates, underlyingIndex);
	        RandomVariable plainValue = plainLookback.getValue(evaluationTime, model);

	        // If the model is NOT Black-Scholes, skip control variate
	        if (!(model instanceof MonteCarloAssetModel) ||
	            !(((MonteCarloAssetModel) model).getModel() instanceof BlackScholesModel)) {
	            System.out.println("Model is not Black–Scholes: using plain Monte Carlo for lookback.");
	            return plainValue;
	        }

	        MonteCarloAssetModel mcModel = (MonteCarloAssetModel) model;
	        BlackScholesModel bsModel = (BlackScholesModel) mcModel.getModel();

	        // 2) Control variate: continuously monitored lookback simulated on SAME paths
	        RandomVariable continuousPayoff = getContinuousLookbackPayoff(evaluationTime, model);

	        // 3)  3) Optimal beta coefficient (minimum variance)
	        double cov = plainValue.covariance(continuousPayoff).doubleValue();
	        double varControl = continuousPayoff.getVariance();
	        double beta = cov / varControl;
	        //System.out.println("beta " + beta);

	        // 4) ANALYTIC value of continuously monitored lookback (control variate expectation)
	        double s0 = model.getAssetValue(0.0, underlyingIndex).getAverage();   // o doubleValue() se costante
	        double r  = bsModel.getRiskFreeRate().doubleValue();
	        double sigma = bsModel.getVolatility().doubleValue();
	        double analyticContinuous =
	                AnalyticPrices.continuouslyMonitoredLookbackCallFixedStrike(s0, r, sigma, maturity,strike);
	        RandomVariable termToSubtract =
	                continuousPayoff.sub(analyticContinuous).mult(beta);

	        return plainValue.sub(termToSubtract);
	    }

	  /**
	     * Payoff of continuously monitored fixed-strike lookback call,
	     * simulated using the SAME paths as the discrete lookback model.
	     * 
	     * CRITICAL: Uses ALL time steps from model discretization (not just monitoringDates)
	     * to approximate continuous monitoring.
	     */
	  private RandomVariable getContinuousLookbackPayoff(
		        double evaluationTime, AssetModelMonteCarloSimulationModel model)
		        throws CalculationException {

		    double[] times = model.getTimeDiscretization().getAsDoubleArray();
		    RandomVariable max = null;
		  //Track running maximum across ALL time discretization points up to maturity
		    for (double t : times) {
		        if (t > maturity + 1e-10) break;
		        RandomVariable s = model.getAssetValue(t, underlyingIndex);
		        max = (max == null) ? s : max.floor(s);   
		    }
		 // Intrinsic value: max(0, maxSoFar - K)
		    RandomVariable payoff = max.sub(strike).floor(0.0);

		 // Risk-neutral discounting + Monte Carlo weights (same as base class)
		    RandomVariable numeraireT   = model.getNumeraire(maturity);
		    RandomVariable weightsT     = model.getMonteCarloWeights(maturity);
		    payoff = payoff.div(numeraireT).mult(weightsT);
		    

		    RandomVariable numeraireEval = model.getNumeraire(evaluationTime);
		    RandomVariable weightsEval   = model.getMonteCarloWeights(evaluationTime);
		    payoff = payoff.mult(numeraireEval).div(weightsEval);

		    return payoff;
		

	
	}

}