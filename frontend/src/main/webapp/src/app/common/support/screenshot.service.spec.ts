import {TestBed} from '@angular/core/testing';
import {ScreenshotService} from './screenshot.service';

const toJpeg = vi.hoisted(() => vi.fn());
const getFontEmbedCSS = vi.hoisted(() => vi.fn());
vi.mock('html-to-image', () => ({toJpeg, getFontEmbedCSS}));

describe('ScreenshotService', () => {
  let service: ScreenshotService;

  const windowMock = {
    document: {body: {clientWidth: 2560}}
  } as unknown as Window;

  beforeEach(() => {
    toJpeg.mockReset();
    getFontEmbedCSS.mockReset();
    getFontEmbedCSS.mockResolvedValue('@font-face{font-family:Roboto}');
    TestBed.configureTestingModule({
      providers: [
        ScreenshotService,
        {provide: Window, useValue: windowMock}
      ]
    });
    service = TestBed.inject(ScreenshotService);
  });

  it('captures the page as a jpeg data url, scaled down to a sendable width', async () => {
    toJpeg.mockResolvedValue('data:image/jpeg;base64,AAAA');

    expect(await service.capture()).toBe('data:image/jpeg;base64,AAAA');

    expect(toJpeg).toHaveBeenCalledWith(windowMock.document.body, {
      quality: 0.7,
      pixelRatio: 0.5,
      backgroundColor: '#ffffff',
      fontEmbedCSS: '@font-face{font-family:Roboto}'
    });
  });

  it('embeds the page fonts only once, even when it retries at a lower quality', async () => {
    toJpeg
      .mockResolvedValueOnce('x'.repeat(2_000_001))
      .mockResolvedValueOnce('data:image/jpeg;base64,small');

    await service.capture();

    expect(getFontEmbedCSS).toHaveBeenCalledTimes(1);
    expect(toJpeg.mock.calls[1][1].fontEmbedCSS).toBe('@font-face{font-family:Roboto}');
  });

  it('still captures, without fonts, when the page fonts cannot be read', async () => {
    getFontEmbedCSS.mockRejectedValue(new Error('cross-origin stylesheet'));
    toJpeg.mockResolvedValue('data:image/jpeg;base64,AAAA');

    expect(await service.capture()).toBe('data:image/jpeg;base64,AAAA');

    expect(toJpeg.mock.calls[0][1].skipFonts).toBe(true);
    expect(toJpeg.mock.calls[0][1].fontEmbedCSS).toBeUndefined();
  });

  it('retries at a lower quality when the first capture is too large to send', async () => {
    toJpeg
      .mockResolvedValueOnce('x'.repeat(2_000_001))
      .mockResolvedValueOnce('data:image/jpeg;base64,small');

    expect(await service.capture()).toBe('data:image/jpeg;base64,small');

    expect(toJpeg).toHaveBeenCalledTimes(2);
    expect(toJpeg.mock.calls[1][1].quality).toBe(0.4);
  });

  it('gives up rather than sending a mail nobody can receive', async () => {
    toJpeg.mockResolvedValue('x'.repeat(2_000_001));

    expect(await service.capture()).toBeNull();
  });

  it('returns null instead of failing the support request when the capture throws', async () => {
    toJpeg.mockRejectedValue(new Error('tainted canvas'));

    expect(await service.capture()).toBeNull();
  });

});
