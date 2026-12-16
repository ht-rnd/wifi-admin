import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it, vi } from 'vitest';
import type { WifiConfiguration } from '../types';
import WifiConfigForm from './WifiConfigForm';

const WPA2_CONFIG: WifiConfiguration = {
  cpeId: 'CPE_001',
  wifiBand: 'BAND_2_4_GHZ',
  ssid: 'Office-2G',
  encryptionType: 'WPA2_PSK',
  password: 'seed-wifi-01',
};

function renderForm(initial: WifiConfiguration = WPA2_CONFIG) {
  const onSave = vi.fn();
  render(<WifiConfigForm initial={initial} onSave={onSave} busy={false} />);
  return { onSave, user: userEvent.setup() };
}

describe('WifiConfigForm', () => {
  it('shows current configuration', () => {
    renderForm();

    expect(screen.getByLabelText('Naziv mreže (SSID)')).toHaveValue('Office-2G');
    expect(screen.getByLabelText('Šifriranje')).toHaveValue('WPA2_PSK');
    expect(screen.getByLabelText('Lozinka mreže')).toHaveValue('seed-wifi-01');
  });

  it('hides password field for open network', async () => {
    const { user } = renderForm();

    await user.selectOptions(screen.getByLabelText('Šifriranje'), 'OPEN');

    expect(screen.queryByLabelText('Lozinka mreže')).not.toBeInTheDocument();
  });

  it('does not save and shows error when WPA2 password is too short', async () => {
    const { onSave, user } = renderForm();

    await user.clear(screen.getByLabelText('Lozinka mreže'));
    await user.type(screen.getByLabelText('Lozinka mreže'), 'kratka');
    await user.click(screen.getByRole('button', { name: 'Spremi' }));

    expect(screen.getByText('Lozinka mora imati 8–63 znakova')).toBeInTheDocument();
    expect(onSave).not.toHaveBeenCalled();
  });

  it('saves open network without password', async () => {
    const { onSave, user } = renderForm();

    await user.selectOptions(screen.getByLabelText('Šifriranje'), 'OPEN');
    await user.click(screen.getByRole('button', { name: 'Spremi' }));

    expect(onSave).toHaveBeenCalledWith({
      cpeId: 'CPE_001',
      wifiBand: 'BAND_2_4_GHZ',
      ssid: 'Office-2G',
      encryptionType: 'OPEN',
    });
  });
});
