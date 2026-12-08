import { ApplicationStatus, StatusChange } from '../../shared/interfaces/application';
import { systemNote } from './application-detail';

const ANNA = { uuid: 'u-1', fullName: 'Anna R' };

function change(toStatus: ApplicationStatus, byUser = true): StatusChange {
  return { fromStatus: null, toStatus, changedBy: byUser ? ANNA : null, changedAt: '2027-01-10T09:00:00Z', comment: null };
}

describe('systemNote', () => {
  it('numbers the interview rounds in the order they were scheduled', () => {
    const history = [change('SUBMITTED'), change('INTERVIEW'), change('INTERVIEW')];

    expect(systemNote(history, 0)).toBeNull();
    expect(systemNote(history, 1)).toEqual({ key: 'application.roundScheduled', params: { number: 1 } });
    expect(systemNote(history, 2)).toEqual({ key: 'application.roundScheduled', params: { number: 2 } });
  });

  it('explains a rejection by the system, but not one by a recruiter', () => {
    const history = [change('SUBMITTED'), change('REJECTED', false)];

    expect(systemNote(history, 1)).toEqual({ key: 'application.positionFilled' });
    expect(systemNote([change('SUBMITTED'), change('REJECTED')], 1)).toBeNull();
  });
});
