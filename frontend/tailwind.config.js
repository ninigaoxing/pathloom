/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{vue,ts}'],
  theme: {
    extend: {
      colors: {
        primary: {
          DEFAULT: '#3A5BD9',
          deep: '#233C9E',
          soft: '#6C8CFF',
          wash: '#EEF2FF'
        },
        ink: {
          DEFAULT: '#12172B',
          soft: '#5A6178',
          faint: '#8C93A8'
        },
        surface: {
          DEFAULT: '#FFFFFF',
          muted: '#F6F7FB',
          line: '#E6E9F2'
        },
        navy: '#0E1330',
        mint: '#16A97A',
        amber: '#F5A623',
        rose: '#E5484D'
      },
      fontFamily: {
        sans: ['"Noto Sans SC"', '"Source Han Sans SC"', '"PingFang SC"',
          '"Microsoft YaHei"', 'system-ui', 'sans-serif']
      },
      borderRadius: {
        card: '20px',
        pill: '999px'
      },
      boxShadow: {
        soft: '0 10px 30px -18px rgba(18, 23, 43, 0.28)',
        lift: '0 24px 48px -28px rgba(35, 60, 158, 0.45)',
        glow: '0 0 0 6px rgba(108, 140, 255, 0.14)'
      },
      keyframes: {
        fadeUp: {
          '0%': { opacity: '0', transform: 'translateY(12px)' },
          '100%': { opacity: '1', transform: 'translateY(0)' }
        },
        breathe: {
          '0%,100%': { opacity: '0.45', transform: 'scale(1)' },
          '50%': { opacity: '1', transform: 'scale(1.35)' }
        },
        shimmer: {
          '0%': { backgroundPosition: '-400px 0' },
          '100%': { backgroundPosition: '400px 0' }
        },
        floatSlow: {
          '0%,100%': { transform: 'translate3d(0,0,0)' },
          '50%': { transform: 'translate3d(0,-14px,0)' }
        }
      },
      animation: {
        fadeUp: 'fadeUp 0.45s cubic-bezier(0.22,1,0.36,1) both',
        breathe: 'breathe 2.8s ease-in-out infinite',
        shimmer: 'shimmer 1.6s linear infinite',
        floatSlow: 'floatSlow 9s ease-in-out infinite'
      }
    }
  },
  plugins: [require('tailwindcss-animate')]
}
