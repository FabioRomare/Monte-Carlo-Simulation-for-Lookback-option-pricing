package it.univr.analyticprices;

import net.finmath.functions.NormalDistribution;

public class AnalyticPrices {

	/**
	 * It returns the analytic price of a floating-strike lookback call with continuous monitoring
	 * when the underlying S has Black–Scholes dynamics.
	 *
	 * It assumes that the contract starts at zero, i.e., the "running minimum" at the start of the contract is
	 * simply S_0.
	 * 
	 * It handles smoothly the limit r → 0.
	 */
	public static double continuouslyMonitoredLookbackCallFloatingStrike(
	        double spotPrice, double interestRate, double volatility, double maturity) {

	    if (maturity <= 0.0 || volatility <= 0.0) {
	        return 0.0;
	    }

	    double sqrtMaturity = Math.sqrt(maturity);
	    double discountFactor = Math.exp(-interestRate * maturity);
	    double a = 0.5 * volatility * sqrtMaturity;

	    // Limit case: r ≈ 0 
	    if (Math.abs(interestRate) < 1e-8) {
	        double phiA = Math.exp(-0.5 * a * a) / Math.sqrt(2.0 * Math.PI);
	        double PhiA = NormalDistribution.cumulativeDistribution(a);
	        double PhiMinusA = NormalDistribution.cumulativeDistribution(-a);

	        // Limit of the σ²/(2r) term as r → 0
	        double limitTerm = spotPrice * (
	                volatility * sqrtMaturity * phiA
	                - 0.5 * volatility * volatility * maturity * PhiMinusA
	        );

	        // Base term: S0 [N(a) − N(−a)]
	        double base = spotPrice * (PhiA - PhiMinusA);

	        return base + limitTerm;
	    }

	    //General case: r ≠ 0
	    double d = (interestRate + 0.5 * volatility * volatility)
	               * maturity / (volatility * sqrtMaturity);

	    double term1 = spotPrice * NormalDistribution.cumulativeDistribution(d);
	    double term2 = -discountFactor * spotPrice
	                   * NormalDistribution.cumulativeDistribution(d - volatility * sqrtMaturity);

	    double bracket = NormalDistribution.cumulativeDistribution(
	                            -d + 2.0 * interestRate * sqrtMaturity / volatility)
	                   - Math.exp(interestRate * maturity)
	                     * NormalDistribution.cumulativeDistribution(-d);

	    double term3 = discountFactor * (volatility * volatility) / (2.0 * interestRate)
	                   * spotPrice * bracket;

	    return term1 + term2 + term3;
	}

	/**
	 * It returns the analytic price of a floating-strike lookback put with continuous monitoring
	 * when the underlying S has Black–Scholes dynamics.
	 *
	 * It assumes that the contract starts at zero, i.e., the "running maximum" at the start of the contract is
	 * simply S_0.
	 * 
	 * It handles smoothly the limit r → 0.
	 */
	public static double continuouslyMonitoredLookbackPutFloatingStrike(
	        double spotPrice, double interestRate, double volatility, double maturity) {

	    if (maturity <= 0.0 || volatility <= 0.0) {
	        return 0.0;
	    }
	    double sqrtMaturity = Math.sqrt(maturity);
	    double discountFactor = Math.exp(-interestRate * maturity);

	    // Limit case: r ≈ 0 
	    if (Math.abs(interestRate) < 1e-8) {
	        double a = 0.5 * volatility * sqrtMaturity; // a = σ√T / 2
	        double phiA = Math.exp(-0.5 * a * a) / Math.sqrt(2.0 * Math.PI);
	        double PhiA = NormalDistribution.cumulativeDistribution(a);
	        double PhiMinusA = NormalDistribution.cumulativeDistribution(-a);

	        // Limit as r → 0 of the σ²/(2r) term (analytically derived)
	        double limitTerm = spotPrice * (
	                volatility * sqrtMaturity * phiA
	              + 0.5 * volatility * volatility * maturity * PhiA
	        );

	        // Base term: -S0 Φ(-a) + S0 Φ(a)
	        double base = spotPrice * (PhiA - PhiMinusA);

	        return base + limitTerm;
	    }

	    // General case: r ≠ 0 
	    double d = (interestRate + 0.5 * volatility * volatility)
	               * maturity / (volatility * sqrtMaturity);

	    double term1 = -spotPrice * NormalDistribution.cumulativeDistribution(-d);
	    double term2 =  discountFactor * spotPrice
	                   * NormalDistribution.cumulativeDistribution(-d + volatility * sqrtMaturity);

	    double bracket = Math.exp(interestRate * maturity)
	                   * NormalDistribution.cumulativeDistribution(d)
	                   - NormalDistribution.cumulativeDistribution(d - 2.0 * interestRate * sqrtMaturity / volatility);

	    double term3 = discountFactor * (volatility * volatility) / (2.0 * interestRate)
	                   * spotPrice * bracket;

	    return term1 + term2 + term3;
	}

	
	/**
	 * It returns the analytic price of a fixed-strike lookback call with continuous monitoring
	 * when the underlying S has Black–Scholes dynamics.
	 *
	 * It assumes that the contract starts at zero, i.e., the "running maximum" at the start of the contract is
	 * simply S_0.
	 * 
	 * It handles smoothly the limit r → 0.
	 */
	public static double continuouslyMonitoredLookbackCallFixedStrike(
			double spotPrice,double riskFreeRate, double volatility, double maturity, double strike) {
		/*
		 * We compute the price via the put-call parity for lookbacks (see for example the book 
		 * "Options, Futures, and Other Derivatives" by Hull)
		 */
		double sMaxStar = Math.max(spotPrice, strike);
		double valueFloatingPut = continuouslyMonitoredLookbackPutFloatingStrike(sMaxStar, riskFreeRate,  volatility, maturity);
		return valueFloatingPut + spotPrice - strike * Math.exp(-riskFreeRate*maturity);  
	}

	/**
	 * It returns the analytic price of a fixed-strike lookback put with continuous monitoring
	 * when the underlying S has Black–Scholes dynamics.
	 *
	 * It assumes that the contract starts at zero, i.e., the "running minimum" at the start of the contract is
	 * simply S_0.
	 * 
	 * It handles smoothly the limit r → 0.
	 */
	public static double continuouslyMonitoredLookbackPutFixedStrike(
			double spotPrice,double riskFreeRate, double volatility, double maturity, double strike) {
		/*
		 * We compute the price via the put-call parity for lookbacks (see for example the book 
		 * "Options, Futures, and Other Derivatives" by Hull)
		 */
		double sMaxStar = Math.min(spotPrice, strike);
		double valueFloatingPut = continuouslyMonitoredLookbackCallFloatingStrike(sMaxStar, riskFreeRate,  volatility, maturity);
		return valueFloatingPut + strike * Math.exp(-riskFreeRate*maturity) - spotPrice;
	}
	
	
	/*
	 * Change the implementation of these methods according to the paper "Connecting discrete and continuous path-dependent
	 * options" by Broadie, Glassermann and Kou that you find in the Moodle page of the lecture
	 */
	
	
	public static double discretelyMonitoredLookbackPutFloatingStrike(
			final double spotPrice,     
			final double riskFreeRate,  
			final double volatility,    
			final double maturity,
			final int numberOfFixingDates)  
	{
		double m = (double) numberOfFixingDates;
	    double T = maturity;
	    double sigma = volatility;
	    double beta1 = riskFreeRate;
	    double term = beta1 * sigma * Math.sqrt(T / m);
	    double Vput=continuouslyMonitoredLookbackPutFloatingStrike(
	    		spotPrice * Math.exp(term),  beta1,  sigma,  T);
	    
	    // Implementa solo la struttura principale: la valutazione analitica precisa richiede implementazione di expectation
	    // Qui uso ± per "+" (call) e "-" (put). Per il caso call prendi il fondo delle formule.
	    double price = 
	          Math.exp(-term) * Vput
	        + (Math.exp(-term) - 1.0) * spotPrice; // o(...) da ignorare nella pratica.

	    return price;
	}
	
	public static double discretelyMonitoredLookbackCallFloatingStrike(
			final double spotPrice,  
			final double riskFreeRate, 
			final double volatility, 
			final double maturity,
			final int numberOfFixingDates) 
	{
		double m = (double) numberOfFixingDates;
	    double T = maturity;
	    double sigma = volatility;
	    double beta1 = riskFreeRate;
	    double term = beta1 * sigma * Math.sqrt(T / m);
	    double Vcall=continuouslyMonitoredLookbackCallFloatingStrike(
	    		spotPrice * Math.exp(-term),  beta1,  sigma,  T);
	    
	    // Implementa solo la struttura principale: la valutazione analitica precisa richiede implementazione di expectation
	    // Qui uso ± per "+" (call) e "-" (put). Per il caso call prendi il fondo delle formule.
	    double price = 
	          Math.exp(term) * Vcall
	        + (Math.exp(term) - 1.0) * spotPrice; // o(...) da ignorare nella pratica.

	    return price;
	}

	public static double discretelyMonitoredLookbackCallFixedStrike(
			double spotPrice,double riskFreeRate, double volatility, double maturity, double strike, int numberOfFixings) {
		double m = (double) numberOfFixings;
	    double T = maturity;
	    double sigma = volatility;
	    double beta1 = riskFreeRate;
	    double term = beta1 * sigma * Math.sqrt(T / m);
	    double Vcall=continuouslyMonitoredLookbackCallFixedStrike(
	    		spotPrice * Math.exp(term),  beta1,  sigma,  T, strike * Math.exp(term));
	    
	    // Implementa solo la struttura principale: la valutazione analitica precisa richiede implementazione di expectation
	    // Qui uso ± per "+" (call) e "-" (put). Per il caso call prendi il fondo delle formule.
	    double price = 
	          Vcall * Math.exp(-term); // o(...) da ignorare nella pratica.

	    return price;
	}

	public static double discretelyMonitoredLookbackPutFixedStrike(
			double spotPrice,double riskFreeRate, double volatility, double maturity, double strike, int numberOfFixings) {
		double m = (double) numberOfFixings;
	    double T = maturity;
	    double sigma = volatility;
	    double beta1 = riskFreeRate;
	    double term = beta1 * sigma * Math.sqrt(T / m);
	    double Vput=continuouslyMonitoredLookbackPutFixedStrike(
	    		spotPrice * Math.exp(-term),  beta1,  sigma,  T, strike * Math.exp(-term));
	    
	    // Implementa solo la struttura principale: la valutazione analitica precisa richiede implementazione di expectation
	    // Qui uso ± per "+" (call) e "-" (put). Per il caso call prendi il fondo delle formule.
	    double price = 
	          Vput * Math.exp(term); // o(...) da ignorare nella pratica.

	    return price;
	}
	
}
