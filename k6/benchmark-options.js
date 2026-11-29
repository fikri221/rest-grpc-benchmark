
const profile = __ENV.PROFILE || 'smoke';

const profiles = {
    smoke: {
        vus: 1,
        iterations: 20,
    },

    steady: {
        executor: 'constant-vus',
        vus: Number(__ENV.VUS || 10),
        duration: __ENV.DURATION || '2m',
    },

    ramp: {
        executor: 'ramping-vus',
        startVUs: 1,
        stages: [
            { duration: '30s', target: 5 },
            { duration: '1m', target: 10 },
            { duration: '1m', target: 25 },
            { duration: '30s', target: 0 },
        ],
    },

    stress: {
        executor: 'ramping-arrival-rate',
        startRate: 5,
        timeUnit: '1s',
        preAllocatedVUs: 20,
        maxVUs: 100,
        stages: [
            { duration: '30s', target: 10 },
            { duration: '1m', target: 25 },
            { duration: '1m', target: 50 },
            { duration: '30s', target: 0 },
        ],
    },
};

export const benchmarkOptions = {
    scenarios: {
        benchmark: profiles[profile] || profiles.smoke,
    },

    summaryTrendStats: [
        'avg',
        'min',
        'med',
        'max',
        'p(50)',
        'p(90)',
        'p(95)',
        'p(99)',
    ],
};
