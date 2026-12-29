import { addDays, ageOf, clock, minutesOf, startOfWeek, toDateStr, toLocalIso } from './dates';

describe('dates', () => {
  it('formate une date et une heure locales sans décalage de fuseau', () => {
    const d = new Date(2027, 0, 5, 9, 30);
    expect(toDateStr(d)).toBe('2027-01-05');
    expect(toLocalIso(d)).toBe('2027-01-05T09:30:00');
  });

  it('trouve le lundi de la semaine, y compris quand la date est un dimanche', () => {
    expect(toDateStr(startOfWeek(new Date(2027, 0, 6)))).toBe('2027-01-04');   // mercredi
    expect(toDateStr(startOfWeek(new Date(2027, 0, 10)))).toBe('2027-01-04');  // dimanche
    expect(toDateStr(startOfWeek(new Date(2027, 0, 4)))).toBe('2027-01-04');   // lundi
  });

  it('ajoute des jours en passant le changement de mois', () => {
    expect(toDateStr(addDays(new Date(2027, 0, 30), 3))).toBe('2027-02-02');
  });

  it('convertit une chaîne ISO en minutes depuis minuit et inversement', () => {
    expect(minutesOf('2027-01-05T09:30:00')).toBe(570);
    expect(clock(570)).toBe('09:30');
    expect(clock(8 * 60)).toBe('08:00');
  });

  describe('ageOf', () => {
    beforeEach(() => { jest.useFakeTimers().setSystemTime(new Date(2027, 5, 15)); });
    afterEach(() => jest.useRealTimers());

    it('calcule l\'âge en tenant compte de l\'anniversaire', () => {
      expect(ageOf('1990-06-14')).toBe(37);   // anniversaire déjà passé
      expect(ageOf('1990-06-16')).toBe(36);   // pas encore fêté
    });

    it('renvoie null sans date de naissance', () => {
      expect(ageOf(null)).toBeNull();
      expect(ageOf(undefined)).toBeNull();
    });
  });
});
